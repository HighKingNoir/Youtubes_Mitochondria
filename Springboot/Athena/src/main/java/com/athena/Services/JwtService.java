package com.athena.Services;


import com.athena.Exception.SivantisException;
import com.athena.Modal.User.Users;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.Date;


@Service
@Slf4j
public class JwtService {
    private final Algorithm HMAC256;

    public JwtService(@Value("${jwt.key}") String jwtKey) {
        this.HMAC256 = Algorithm.HMAC256(jwtKey);
    }


    @Value("${url}")
    private String url;

    // @dev Gets the username from the JWT token
    public String extractUsername(String Token){
            return JWT.decode(getToken(Token)).getClaim("username").asString();
    }

    // @dev Gets the username from the JWT token
    public String extractUserId(String Token){
        return JWT.decode(getToken(Token)).getSubject();
    }



    // @dev generates a new JWT
    public String generateToken(Users user){
        return JWT.create()
                .withIssuer(url)
                .withSubject(user.getUserId())
                .withClaim("username", user.getUsername())
                .withClaim("type", "ACCESS")
                .withExpiresAt(new Date(System.currentTimeMillis() + 60000 * 15))
                .withIssuedAt(new Date(System.currentTimeMillis()))
                .sign(HMAC256);
    }

    // Pass the user object, not the old token string
    public String generateRefreshToken(String userId) {
        return JWT.create()
                .withIssuer(url)
                .withSubject(userId)
                .withClaim("type", "REFRESH")
                .withExpiresAt(new Date(System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 7)) // 7 days
                .withIssuedAt(new Date(System.currentTimeMillis()))
                .sign(HMAC256);
    }

    // @dev Checks if the JWT matches the username on file and hasn't expired
    public boolean isTokenValid(String token, UserDetails userDetails){
        final String Username = extractUsername(getToken(token));
        return (Username.equals(userDetails.getUsername())) && !isTokenExpired(getToken(token));
    }

    // @dev Checks if the JWT was issued from Sivantis
    public boolean isVerifiedAccessToken(String accessToken){
        try {
            JWT.require(HMAC256).withIssuer(url).withClaim("type", "ACCESS").build().verify(getToken(accessToken));
        }catch (JWTVerificationException E) {
           throw new SivantisException("JWT token can't be confirmed");
        }
        return true;
    }

    public DecodedJWT isVerifiedRefreshToken(String refreshToken){
        return JWT.require(HMAC256)
                .withIssuer(url)
                .withClaim("type", "REFRESH")
                .build()
                .verify(refreshToken);
    }

    public String getToken(String JWT) {
        return JWT.startsWith("Bearer ")
                ? JWT.substring(7)
                : JWT;
    }

    // @ Checks if the JWT expiration has been reached
    public boolean isTokenExpired(String token){
        return JWT.decode(getToken(token)).getExpiresAt().before(new Date());
    }

}
