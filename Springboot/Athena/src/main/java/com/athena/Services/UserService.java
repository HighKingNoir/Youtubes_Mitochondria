package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Job.JobType;
import com.athena.Modal.Job.Jobs;
import com.athena.Modal.Mail.NotificationEmail;
import com.athena.Modal.Mail.NotificationEmailEnum;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.User.NewEmailInfo;
import com.athena.Modal.User.Users;
import com.auth0.jwt.JWT;
import org.springframework.dao.DuplicateKeyException;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class UserService {
    private final JwtService jwtService;
    private final MailService mailService;
    private final MongoDBService mongoDBService;
    private final PasswordEncoder passwordEncoder;
    private final EncryptionService encryptionService;
    private final TwoFactorAuthenticationService TFAService;
    private final ContractServiceInterface contractServiceInterface;

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Scheduled(cron = "0 0 22 ? * THU", zone = "America/New_York")
    @SchedulerLock(name = "sendWeeklyMana", lockAtMostFor = "PT1M", lockAtLeastFor = "PT30S")
    public void sendWeeklyMana(){
        try {
            mongoDBService.insert(
                    Jobs.builder()
                            .jobType(JobType.SendWeeklyMana)
                            .build()
            );
        } catch (DuplicateKeyException ignored) {}
    }

    @Scheduled(cron = "0 0 0 * * ?", zone = "America/New_York")
    @SchedulerLock(name = "deleteAccounts", lockAtMostFor = "PT1M", lockAtLeastFor = "PT30S")
    public void deleteAccounts() {
        Instant now = Instant.now();
        Query deleteRequestedQuery = new Query(
                new Criteria().andOperator(
                        Criteria.where("deleteRequest").is(true),
                        Criteria.where("deleteAccountDate").lt(now)
                )
        );
        mongoDBService.remove(deleteRequestedQuery, Users.class);

        Instant cutoff = now.minus(Duration.ofDays(30));
        Query inactiveQuery = new Query(
                new Criteria().andOperator(
                        Criteria.where("enabled").is(false),
                        Criteria.where("creationDate").lt(cutoff)
                )
        );
        mongoDBService.remove(inactiveQuery, Users.class);
    }

    @Scheduled(cron = "0 0 1 * * *", zone = "America/New_York")
    @SchedulerLock(name = "checkBannedUsers", lockAtMostFor = "PT1M", lockAtLeastFor = "PT30S")
    public void checkBannedUsers(){
        LocalDate currentDate = LocalDate.now();
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("isBanned").is(true),
                        Criteria.where("unbanDate").is(currentDate)
                )
        );
        Update update = new Update().set("isBanned", false);
        mongoDBService.updateMulti(query, update, Users.class);
    }


    public AuthenticationResponse setPersonalWallet(PersonalWalletRequest personalWalletRequest, String JWT) throws Exception {
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("personalWallet").include("mfaEnabled")
                .include("isContentCreator").include("nextWalletChangeTime").include("mfaSecret");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );
        if(user.getPersonalWallet() != null && user.getPersonalWallet().equals(personalWalletRequest.personalWallet())){
            throw new SivantisException("This wallet is already set as your personal wallet");
        }
        if(user.getMfaEnabled() && !personalWalletRequest.code().isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), personalWalletRequest.code())){
                throw new SivantisException("Incorrect Code");
            }
            Users updatedUser = tryUpdateWallet(user.getUserId(), personalWalletRequest.personalWallet(), user.isContentCreator());
            if (updatedUser == null) {
                throw new SivantisException("Wallet cannot be updated until " + user.getNextWalletChangeTime());
            }
            if(user.isContentCreator()){
                contractServiceInterface.updatePersonalWallet(user.getUserId(), personalWalletRequest.personalWallet());
            }
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        Users updatedUser = tryUpdateWallet(user.getUserId(), personalWalletRequest.personalWallet(), user.isContentCreator());
        if (updatedUser == null) {
            throw new SivantisException("Wallet cannot be updated until " + user.getNextWalletChangeTime());
        }
        if(user.isContentCreator()){
            contractServiceInterface.updatePersonalWallet(user.getUserId(), personalWalletRequest.personalWallet());
        }
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .build();
    }

    public Users tryUpdateWallet(String userId, String newWallet, boolean isContentCreator) {
        Instant now = Instant.now();
        Query query = new Query(Criteria
                .where("_id").is(userId)
                .and("nextWalletChangeTime").lt(now)
        );
        query.fields().include("_id");

        Update update = new Update().set("nextWalletChangeTime", now.plus(1, ChronoUnit.DAYS));
        if (isContentCreator) update.set("scheduledPersonalWallet", newWallet);
        else update.set("personalWallet", newWallet);

        return mongoDBService.findModifyAndReturnNew(query, update, Users.class);
    }

    public void deletePurchasedVideo(String contentID, String JWT) {
        Query contentQuery = new Query(Criteria.where("_id").is(contentID));
        contentQuery.fields().include("_id").include("contentEnum");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content Not Found")
        );
        if(!content.getContentEnum().equals(ContentEnum.Inactive)){
            throw new SivantisException("Content must be Inactive to delete");
        }

        String userId = jwtService.extractUserId(JWT);
        Query paymentQuery = new Query(Criteria.where("contentId").is(contentID)
                .and("buyerId").is(userId));
        paymentQuery.fields().include("_id").include("status");
        var payment = mongoDBService.findOptional(paymentQuery, Payment.class).orElseThrow(
                () -> new SivantisException("Payment Not Found")
        );
        if(!payment.getStatus().equals(PaymentEnum.RefundedPurchase)){
            throw new SivantisException("Must be refunded to delete");
        }
        mongoDBService.remove(paymentQuery, Payment.class);
    }

    public String getNextWalletChangeTime(String JWT){
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("nextWalletChangeTime");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );
        if(user.getNextWalletChangeTime().isAfter(Instant.now())){
            long timeDifferenceSeconds = Duration.between(Instant.now(), user.getNextWalletChangeTime()).getSeconds();
            long hoursRemaining = timeDifferenceSeconds / 3600;
            long minutesRemaining = (timeDifferenceSeconds % 3600) / 60;
            if(hoursRemaining > 1){
                return "Next Wallet Change in " + hoursRemaining + "hrs " + minutesRemaining + "min(s)";
            }
            if(hoursRemaining == 1){
                return "Next Wallet Change in " + hoursRemaining + "hr " + minutesRemaining + "min(s)";
            }
            return "Next Wallet Change in " + minutesRemaining + "min(s)" ;
        }
        return null;
    }

    public AuthenticationResponse changeEmail(ChangeEmailRequest changeEmailRequest, String JWT) throws Exception {
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("mfaEnabled")
                .include("newEmailInfo").include("mfaSecret");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );
        if(Instant.now().isAfter(user.getNewEmailInfo().getExpiration())){
            throw new SivantisException("Verification Codes have Expired");
        }
        if (!changeEmailRequest.getCurrentEmailVerificationCode().equalsIgnoreCase(user.getNewEmailInfo().getCurrentEmailVerificationCode())){
            throw new SivantisException("Current Email Verification Code is Incorrect");
        }
        if (!changeEmailRequest.getNewEmailVerificationCode().equalsIgnoreCase(user.getNewEmailInfo().getNewEmailVerificationCode())){
            throw new SivantisException("New Email Verification Code is Incorrect");
        }

        //2FA is enabled
        if(user.getMfaEnabled() && !changeEmailRequest.getCode().isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), changeEmailRequest.getCode())){
                throw new SivantisException("Incorrect Code");
            }
            changeEmail(user.getUserId(), user.getNewEmailInfo().getNewEmail());
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        changeEmail(user.getUserId(), user.getNewEmailInfo().getNewEmail());
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .build();
    }

    public void changeEmailInitiation(String newEmail, String JWT){
        Query emailQuery = new Query(Criteria.where("email").is(newEmail));
        if (mongoDBService.exists(emailQuery, Users.class)) throw new SivantisException("Email already exists: " + newEmail);

        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("email").include("_id");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );

        var currentEmailVerificationCode = generateCode(6);
        var newEmailVerificationCode = generateCode(6);
        NewEmailInfo newEmailInfo = NewEmailInfo.builder()
                .newEmailVerificationCode(newEmailVerificationCode)
                .currentEmailVerificationCode(currentEmailVerificationCode)
                .newEmail(newEmail)
                .expiration(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build();

        mailService.sendEmail(new NotificationEmail("Change Email",
                user.getEmail(),
                currentEmailVerificationCode,
                NotificationEmailEnum.ChangeEmail));

        mailService.sendEmail(new NotificationEmail("Change Email",
                newEmail,
                newEmailVerificationCode,
                NotificationEmailEnum.ChangeEmail));

        Update update = new Update().set("newEmailInfo", newEmailInfo);
        mongoDBService.updateFirst(query, update, Users.class);
    }

    public String generateCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = RANDOM.nextInt(CHARACTERS.length());
            sb.append(CHARACTERS.charAt(index));
        }
        return sb.toString();
    }

    private void changeEmail(String userId, String newEmail){
        Query query = new Query(Criteria.where("_id").is(userId));
        Update update = new Update().set("email", newEmail).unset("newEmailInfo");
        mongoDBService.updateFirst(query, update, Users.class);
    }


    public AuthenticationResponse toggle2FA(String code, String JWT) throws Exception {
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("mfaEnabled").include("mfaSecret");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );
        //2FA is enabled
        if(user.getMfaEnabled()){
            if(!code.isEmpty()){
                if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), code)){
                    throw new SivantisException("Incorrect Code");
                }
                //disable 2FA
                toggleTFA(user.getUserId(), false);
                return AuthenticationResponse.builder()
                        .mfaEnabled(false)
                        .build();
            }
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        //2FA is not enabled yet
        if(!code.isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), code)){
                throw new SivantisException("Incorrect Code");
            }
            //Enable 2FA
            toggleTFA(user.getUserId(), true);
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        String mfaSecret = encryptionService.encrypt(TFAService.generateNewSecret());
        Update update = new Update().set("mfaSecret", mfaSecret);
        mongoDBService.updateFirst(query, update, Users.class);
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .secretImageUri(TFAService.generateQRCodeImageUrl(encryptionService.decrypt(mfaSecret)))
                .build();

    }

    private void toggleTFA(String userId, boolean mfaEnabled){
        Query query = new Query(Criteria.where("_id").is(userId));
        Update update = new Update().set("mfaEnabled", mfaEnabled);
        mongoDBService.updateFirst(query, update, Users.class);
    }


    public AuthenticationResponse changeUsername(UsernameChangeRequest usernameChangeRequest, String JWT) throws Exception {
        Query usernameQuery = new Query(Criteria.where("username").is(usernameChangeRequest.getUsername()));
        if (mongoDBService.exists(usernameQuery, Users.class)) throw new SivantisException("Username already exist");

        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("username").include("_id").include("mfaSecret").include("mfaEnabled");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );

        if(user.getUsername().equals(usernameChangeRequest.getUsername())){
            throw new SivantisException("No change to Username");
        }
        if(user.getMfaEnabled() && !usernameChangeRequest.getCode().isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), usernameChangeRequest.getCode())){
                throw new SivantisException("Incorrect Code");
            }
            user.setUsername(usernameChangeRequest.getUsername());
            Update update = new Update().set("username", usernameChangeRequest.getUsername());
            mongoDBService.updateFirst(query, update, Users.class);
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .jwtToken(jwtService.generateToken(user))
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        user.setUsername(usernameChangeRequest.getUsername());
        Update update = new Update().set("username", usernameChangeRequest.getUsername());
        mongoDBService.updateFirst(query, update, Users.class);
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .jwtToken(jwtService.generateToken(user))
                .build();
    }

    public AuthenticationResponse changePassword(PasswordChangeRequest passwordChangeRequest, String JWT) throws Exception {
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("password").include("_id").include("mfaSecret").include("mfaEnabled");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );

        if (!passwordEncoder.matches(passwordChangeRequest.getCurrentPassword(), user.getPassword())) {
            throw new SivantisException("Current password entered is incorrect");
        }
        if(user.getMfaEnabled() && !passwordChangeRequest.getCode().isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), passwordChangeRequest.getCode())){
                throw new SivantisException("Incorrect Code");
            }
            changePassword(user.getUserId(), passwordEncoder.encode(passwordChangeRequest.getNewPassword()));
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        changePassword(user.getUserId(), passwordEncoder.encode(passwordChangeRequest.getNewPassword()));
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .build();
    }

    private void changePassword(String userID, String newPassword){
        Query query = new Query(Criteria.where("_id").is(userID));
        Update update = new Update().set("password", newPassword);
        mongoDBService.updateFirst(query, update, Users.class);
    }

    public AuthenticationResponse deleteUser(String code, String JWT) throws Exception {
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("mfaSecret").include("mfaEnabled");
        var user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );

        Query contentQuery = new Query(Criteria.where("creatorId").is(user.getUserId())
                .and("contentEnum").ne(ContentEnum.Inactive));
        if(mongoDBService.exists(contentQuery, Content.class)){
            throw new SivantisException("All Content Must Be Inactive To Delete Account");
        }
        if(user.getMfaEnabled() && !code.isEmpty()){
            if (!TFAService.isOtpValid(encryptionService.decrypt(user.getMfaSecret()), code)){
                throw new SivantisException("Incorrect Code");
            }
            deleteAccountRequest(user.getUserId());
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        if(user.getMfaEnabled()){
            return AuthenticationResponse.builder()
                    .mfaEnabled(true)
                    .build();
        }
        deleteAccountRequest(user.getUserId());
        return AuthenticationResponse.builder()
                .mfaEnabled(false)
                .build();
    }

    private void deleteAccountRequest(String userId){
        Query query = new Query(Criteria.where("_id").is(userId));
        Update update = new Update()
                .setOnInsert("deleteAccountDate", Instant.now().plus(30, ChronoUnit.DAYS))
                .set("deleteRequest", true);
        mongoDBService.updateFirst(query, update, Users.class);
    }

}
