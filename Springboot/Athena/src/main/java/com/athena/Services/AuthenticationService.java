package com.athena.Services;


import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Mail.NotificationEmail;
import com.athena.Modal.Mail.NotificationEmailEnum;
import com.athena.Modal.User.Role;
import com.athena.Modal.User.Users;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthenticationService {

    private final JwtService jwtService;
    private final MailService mailService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authManager;
    private final EncryptionService encryptionService;
    private final TwoFactorAuthenticationService TFAService;

    Random random = new Random();

    private GoogleIdTokenVerifier verifier;

    @PostConstruct
    void initVerifier() {
        if (googleClientId.isEmpty()) return;
        verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(googleClientId))
                .build();
    }

    @Value("${google.clientId:}")
    private String googleClientId;

    @Value("${url}")
    private String url;

    @Value("${recaptcha.secret.key:}")
    private String recaptchaSecretKey;

    // @dev Generates a new user and Sends verification email
    public void registerUser(RegisterRequest request) {
        Query query = new Query(Criteria.where("email").is(request.getEmail())
                .orOperator(Criteria.where("username").is(request.getUsername())));
        query.collation(Collation.of("en").strength(Collation.ComparisonLevel.secondary()));
        if (mongoDBService.exists(query, Users.class)) throw new SivantisException("User with this Email OR Username already exist");
        verifyRecaptcha(request.getRecaptchaToken());
        var user = Users.builder()
                .userId(ObjectId.get().toHexString())
                .email(request.getEmail())
                .username(request.getUsername())
                .googleSubject(null)
                //UserChannelDetails
                        .personalWallet(null)
                        .isViolator(false)
                //UserContentDetails
                        .videosPosted(0)
                        .totalHype(0.0)
                        .rank(1)
                //UserDetails not saved to the client
                        .contentCreatorPending(false)
                        .password(passwordEncoder.encode(request.getPassword()))
                        .allowedDevelopingVideos(0)
                        .role(Role.USER)
                        .enabled(false)
                        .creationDate(Instant.now())
                        .isContentCreator(false)
                        .nextWalletChangeTime(Instant.now())
                        .mfaEnabled(false)
                        .secret(TFAService.generateNewSecret())
                        .secretExpiration(Instant.now().plus(2, ChronoUnit.HOURS))
                        .deleteRequest(false)
                        .broughtMasterPass(false)
                        .broughtArchonPass(false)
                        .isBanned(false)
                .build();
        sendActivationEmail(user.getEmail(), user.getSecret());
        mongoDBService.insert(user);
        messageService.newUserMessage(user.getUserId());

    }

    private void verifyRecaptcha(String response) {
        if (recaptchaSecretKey == null || response.isEmpty()) {
            return;
        }

        String url = "https://www.google.com/recaptcha/api/siteverify";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("secret", recaptchaSecretKey);
        body.add("response", response);

        RecaptchaResponse recaptchaResponse = RestClient.create()
                .post()
                .uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(RecaptchaResponse.class);

        if (recaptchaResponse == null
                || !recaptchaResponse.success()
                || recaptchaResponse.score() == null
                || recaptchaResponse.score() < 0.5) {
            throw new SivantisException("Recaptcha Verification Failed. Try Again.");
        }
    }

    public void resendActivationEmail(String email) {
        Query query = new Query(Criteria.where("email").is(email));
        String secret = TFAService.generateNewSecret();
        Update update = new Update().set("secret", secret)
                .set("secretExpiration", Instant.now().plus(2, ChronoUnit.HOURS));
        mongoDBService.updateFirst(query, update, Users.class);
        sendActivationEmail(email, secret);
    }

    public void resendForgotPasswordEmail(String email) {
        Query query = new Query(Criteria.where("email").is(email));
        String secret = TFAService.generateNewSecret();
        Update update = new Update().set("secret", secret)
                .set("secretExpiration", Instant.now().plus(2, ChronoUnit.HOURS));
        mongoDBService.updateFirst(query, update, Users.class);
        sendForgotPasswordEmail(email, secret);
    }

    private void sendActivationEmail(String email, String secret){
        mailService.sendEmail(new NotificationEmail("Please Activate your Account",
                email,
                url + "/Enable/" + secret,
                NotificationEmailEnum.Activation
                ));
    }

    private void sendForgotPasswordEmail(String email, String secret){
        mailService.sendEmail(new NotificationEmail("Password Reset",
                email,
                url + "/ForgotPassword/" + secret,
                NotificationEmailEnum.ForgotPassword));
    }

    public AuthenticationResponse forgotPassword(ForgotPasswordRequest forgotPasswordRequest)  {
        if (forgotPasswordRequest.getSecret() != null && !forgotPasswordRequest.getSecret().isEmpty()) {
            Query query = new Query(Criteria.where("secret").is(forgotPasswordRequest.getSecret()));
            query.fields().include("secretExpiration").include("_id");
            Users user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                    () -> new SivantisException("User Not Found.")
            );
            if(secretHasExpired(user.getSecretExpiration())) throw new SivantisException("Secret Has Expired");
            Query userQuery = new Query(Criteria.where("_id").is(user.getUserId()));
            Update update = new Update().set("secret", null)
                    .set("password", passwordEncoder.encode(forgotPasswordRequest.getNewPassword()));
            mongoDBService.updateFirst(userQuery, update, Users.class);
            return AuthenticationResponse.builder()
                    .mfaEnabled(false)
                    .build();
        }
        else {
            Query query = new Query(Criteria.where("username").is(forgotPasswordRequest.getUsername()));
            query.fields().include("_id").include("email");

            String secret = TFAService.generateNewSecret();
            Update update = new Update().set("secret", secret)
                    .set("secretExpiration", Instant.now().plus(2, ChronoUnit.HOURS));
            Users user = mongoDBService.findAndModify(query, update, Users.class);
            if (user == null) throw new SivantisException("User not found");
            sendForgotPasswordEmail(user.getEmail(), secret);
            return AuthenticationResponse.builder()
                    .email(user.getEmail())
                    .build();
        }
    }


    // @dev Logs in a user with their Sivantis credentials
    public AuthenticationResponse login(LoginRequest request) throws Exception {
        Query query = new Query(Criteria.where("username").is(request.username()));
        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(),
                            request.password()
                    )
            );
        } catch (DisabledException e) {
            query.fields().include("_id").include("email");

            String secret = TFAService.generateNewSecret();
            Update update = new Update().set("secret", secret)
                    .set("secretExpiration", Instant.now().plus(2, ChronoUnit.HOURS));
            Users user = mongoDBService.findAndModify(query, update, Users.class);
            if (user == null) throw new SivantisException("User not found");
            sendActivationEmail(user.getEmail(), secret);
            return AuthenticationResponse.builder()
                    .invalidEmail(true)
                    .email(user.getEmail())
                    .build();
        }
        catch (LockedException e){
            query.fields().include("_id").include("unbanDate");
            Users user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                    () -> new SivantisException("User not found")
            );
            throw new SivantisException("Your account is banned until " + user.getUnbanDate());
        }
        query.fields().include("_id").include("mfaEnabled").include("mfaSecret")
                .include("deleteRequest").include("username");
        Users user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        if(user.getDeleteRequest()) {
            Update update = new Update().set("deleteRequest", false);
            mongoDBService.updateFirst(query, update, Users.class);
        }
        if(user.getMfaEnabled() && !request.code().isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), request.code())){
                throw new SivantisException("Incorrect Code");
            }
            verifyRecaptcha(request.recaptchaToken());
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .invalidEmail(false)
                    .jwtToken(jwtService.generateToken(user))
                    .userId(user.getUserId())
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .invalidEmail(false)
                    .build();
        }
        verifyRecaptcha(request.recaptchaToken());
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .invalidEmail(false)
                .jwtToken(jwtService.generateToken(user))
                .userId(user.getUserId())
                .build();
    }

    //done
    // @dev Logs in a user with their Google credentials
    public AuthenticationResponse googleLogin(GoogleLoginRequest googleLoginRequest) throws Exception {
        var payload = validateGoogleJWT(googleLoginRequest.googleJWT());

        Query subjectQuery = new Query(Criteria.where("googleSubject").is(payload.getSubject()));
        Optional<Users> optionalUser = mongoDBService.findOptional(subjectQuery, Users.class);

        if (optionalUser.isEmpty()) {
            Query emailQuery = new Query(Criteria.where("email").is(payload.getEmail()));
            optionalUser = mongoDBService.findOptional(emailQuery, Users.class);
        }

        if (optionalUser.isPresent()) {
            return processExistingUserLogin(optionalUser.get(), googleLoginRequest.code());
        }

        var newUser = generateNewGoogleUser(payload);
        checkGoogleUserName(newUser);
        messageService.newUserMessage(newUser.getUserId());

        if (newUser.isEnabled()) {
            return AuthenticationResponse.builder()
                    .newUser(true)
                    .invalidEmail(false)
                    .jwtToken(jwtService.generateToken(newUser))
                    .userId(newUser.getUserId())
                    .build();
        }

        newUser.setSecret(TFAService.generateNewSecret());
        newUser.setSecretExpiration(Instant.now().plus(2, ChronoUnit.HOURS));
        mongoDBService.save(newUser);
        sendActivationEmail(newUser.getEmail(), newUser.getSecret());

        return AuthenticationResponse.builder()
                .newUser(true)
                .invalidEmail(true)
                .email(newUser.getEmail())
                .build();
    }

    private AuthenticationResponse processExistingUserLogin(Users user, String mfaCode) throws Exception {
        if (user.getIsBanned()) {
            throw new SivantisException("Your account is banned until " + user.getUnbanDate());
        }

        if (user.getDeleteRequest()) {
            user.setDeleteRequest(false);
            mongoDBService.save(user);
        }

        if (!user.isEnabled()) {
            user.setSecret(TFAService.generateNewSecret());
            user.setSecretExpiration(Instant.now().plus(2, ChronoUnit.HOURS));
            mongoDBService.save(user);
            sendActivationEmail(user.getEmail(), user.getSecret());
            return AuthenticationResponse.builder()
                    .newUser(false)
                    .invalidEmail(true)
                    .email(user.getEmail())
                    .build();
        }

        if (user.getMfaEnabled() && mfaCode != null && !mfaCode.isEmpty()) {
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), mfaCode)) {
                throw new SivantisException("Incorrect Code");
            }
            return AuthenticationResponse.builder()
                    .newUser(false)
                    .invalidEmail(false)
                    .mfaEnabled(true)
                    .jwtToken(jwtService.generateToken(user))
                    .userId(user.getUserId())
                    .build();
        }

        if (user.getMfaEnabled()) {
            return AuthenticationResponse.builder()
                    .newUser(false)
                    .invalidEmail(false)
                    .mfaEnabled(true)
                    .build();
        }

        return AuthenticationResponse.builder()
                .jwtToken(jwtService.generateToken(user))
                .newUser(false)
                .invalidEmail(false)
                .mfaEnabled(false)
                .build();
    }

    private void checkGoogleUserName(Users user) {
        Query usernameQuery = new Query(Criteria.where("username").is(user.getUsername()));

        var originalUsername = user.getUsername();
        int attempts = 0;
        while(mongoDBService.exists(usernameQuery, Users.class) && attempts != 5){
            user.setUsername(originalUsername + "#" + randomThreeDigitNumber());
            usernameQuery = new Query(Criteria.where("username").is(user.getUsername()));
            attempts++;
        }
        if(attempts == 5){
            throw new SivantisException("Couldn't generate username");
        }
        mongoDBService.insert(user);
    }

    private Integer randomThreeDigitNumber(){
        int min = 100;
        int max = 999;
        return random.nextInt(max - min + 1) + min;
    }

    // @dev Checks if the received Google JWT is valid
    private GoogleIdToken.Payload validateGoogleJWT(String GoogleJWT) throws GeneralSecurityException, IOException {
        if (verifier == null) {
            throw new SivantisException("Cannot validate Google JWT without setting google.clientId in application-dev.properties file");
        }
        GoogleIdToken idToken = verifier.verify(GoogleJWT);
        if (idToken == null) {
            throw new SivantisException("Invalid GoogleId token");
        }
        return idToken.getPayload();
    }

    // @dev Generates a new user account using Google credentials
    private Users generateNewGoogleUser(GoogleIdToken.Payload payload) {
        var User = Users.builder()
                .userId(ObjectId.get().toHexString())
                .email(payload.getEmail())
                .username(extractText((String) payload.get("name")))
                .googleSubject(payload.getSubject())
                //UserChannelDetails
                .personalWallet(null)
                .isViolator(false)
                //UserContentDetails
                .videosPosted(0)
                .totalHype(0.0)
                .rank(1)
                //UserDetails not sent to the client
                .contentCreatorPending(false)
                .password(null)
                .allowedDevelopingVideos(0)
                .role(Role.USER)
                .enabled(payload.getEmailVerified())
                .creationDate(Instant.now())
                .isContentCreator(false)
                .nextWalletChangeTime(Instant.now())
                .mfaEnabled(false)
                .deleteRequest(false)
                .broughtMasterPass(false)
                .broughtArchonPass(false)
                .isBanned(false)
                .build();
        messageService.newUserMessage(User.getUserId());
        return User;
    }

    // @dev Enables the user account
    public AuthenticationResponse fetchUserAndEnable(String secret) {
        Query query = new Query(Criteria.where("secret").is(secret));
        Users user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        if(secretHasExpired(user.getSecretExpiration())){
            throw new SivantisException("Secret Has Expired");
        }
        user.setEnabled(true);
        user.setSecret(null);
        mongoDBService.save(user);
        return AuthenticationResponse.builder()
                .jwtToken(jwtService.generateToken(user))
                .userId(user.getUserId())
                .invalidEmail(false)
                .mfaEnabled(false)
                .build();
    }

    private Boolean secretHasExpired(Instant secretExpiration){
        return Instant.now().isAfter(secretExpiration);
    }

    private String extractText(String input) {
        // Define a regular expression to match text inside parentheses
        String regex = "\\(([^)]+)\\)";

        // Attempt to find text inside parentheses
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            // Return text inside parentheses if found
            return matcher.group(1);
        } else {
            // If no parentheses found, return the first word
            return input.split("\\s")[0];
        }
    }
}











