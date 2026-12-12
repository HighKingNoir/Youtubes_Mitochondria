package com.athena.Controller;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.User.Users;
import com.athena.Services.AuthenticationService;
import com.athena.Services.JwtService;
import com.athena.Services.MongoDBService;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Authentication")
public class AuthenticationController {
    private final JwtService jwtService;
    private final MongoDBService mongoDBService;
    private final AuthenticationService authenticationService;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @PostMapping("/Refresh")
    public ResponseEntity<AuthenticationResponse> refreshToken(
            @CookieValue(name = "refresh_token", required = false) String refreshToken) {

        if (refreshToken == null || refreshToken.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            DecodedJWT decodedJWT = jwtService.isVerifiedRefreshToken(refreshToken);
            String userId = decodedJWT.getSubject();

            if (userId == null || userId.isEmpty()) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

            Query query = new Query(Criteria.where("_id").is(userId));
            Users user = mongoDBService.findOptional(query, Users.class)
                    .orElseThrow(() -> new SivantisException("User not found"));

            if (Boolean.TRUE.equals(user.getDeleteRequest())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            String newAccessToken = jwtService.generateToken(user);
            return ResponseEntity.ok(AuthenticationResponse.builder()
                    .jwtToken(newAccessToken)
                    .build());

        } catch (JWTVerificationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/Exist/Username/{username}")
    // @dev Generates a new user entity
    public ResponseEntity<Boolean> usernameExist(@PathVariable String username) {
        Query query = new Query(Criteria.where("username").is(username));
        query.collation(Collation.of("en").strength(Collation.ComparisonLevel.secondary()));
        return new ResponseEntity<>(mongoDBService.exists(query, Users.class), HttpStatus.OK);
    }

    @GetMapping("/Exist/Email/{email}")
    // @dev Generates a new user entity
    public ResponseEntity<Boolean> emailExist(@PathVariable String email) {
        Query query = new Query(Criteria.where("email").is(email));
        query.collation(Collation.of("en").strength(Collation.ComparisonLevel.secondary()));
        return new ResponseEntity<>(mongoDBService.exists(query, Users.class), HttpStatus.OK);
    }

    @PostMapping("/Register")
    // @dev Generates a new user entity
    public ResponseEntity<String> register(@RequestBody @Valid RegisterRequest request) {
        authenticationService.registerUser(request);
        return new ResponseEntity<>("Account Registered", HttpStatus.CREATED);
    }

    @PostMapping("/AccountVerified/{secret}")
    // @dev Sets user to enabled
    public ResponseEntity<AuthenticationResponse> enableUser(@PathVariable String secret) {
        AuthenticationResponse response = authenticationService.fetchUserAndEnable(secret);
        return generateRefreshResponse(response);
    }

    @GetMapping("/ResendActivationEmail/{email}")
    // @dev Sets user to enabled
    public ResponseEntity<String> resendActivationEmail(@PathVariable String email) {
        authenticationService.resendActivationEmail(email);
        return new ResponseEntity<>("Activation Email resent", HttpStatus.OK);
    }

    @GetMapping("/ResendForgotPasswordEmail/{email}")
    // @dev Sets user to enabled
    public ResponseEntity<String> resendForgotPasswordEmail(@PathVariable String email) {
        authenticationService.resendForgotPasswordEmail(email);
        return new ResponseEntity<>("Forgot Password Email resent", HttpStatus.OK);
    }

    @PutMapping("/ForgotPassword")
    // @dev Sets user to enabled
    public ResponseEntity<AuthenticationResponse> forgotPassword(@RequestBody @Valid ForgotPasswordRequest forgotPasswordRequest) throws Exception {
        return new ResponseEntity<>(authenticationService.forgotPassword(forgotPasswordRequest), HttpStatus.OK);
    }

    @PostMapping("/Login")
    // @dev Generates a JWT using Sivantis credentials
    public ResponseEntity<AuthenticationResponse> login(@RequestBody LoginRequest loginRequest) throws Exception {
        AuthenticationResponse response = authenticationService.login(loginRequest);
        return generateRefreshResponse(response);

    }

    @PostMapping("/GoogleLogin")
    // @dev Generates JWT using Google credentials
    public ResponseEntity<AuthenticationResponse> googleLogin(@RequestBody GoogleLoginRequest googleLoginRequest) throws Exception {
        AuthenticationResponse response = authenticationService.googleLogin(googleLoginRequest);
        return generateRefreshResponse(response);
    }

    @PostMapping("/Logout")
    public ResponseEntity<Void> logout() {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        ResponseCookie deleteCookie = ResponseCookie.from("refresh_token", "")
                .httpOnly(true)
                .secure(isProd)
                .path("/")
                .maxAge(0)
                .sameSite(isProd ? "None" : "Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, deleteCookie.toString())
                .build();
    }

    private ResponseEntity<AuthenticationResponse> generateRefreshResponse(AuthenticationResponse response) {
        if (response.invalidEmail() || (response.mfaEnabled() && response.jwtToken() == null)) {
            return ResponseEntity.ok(response);
        }

        String refreshToken = jwtService.generateRefreshToken(response.userId());
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        ResponseCookie springCookie = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(response);
    }

}
