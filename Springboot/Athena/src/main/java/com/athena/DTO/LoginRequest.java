package com.athena.DTO;


public record LoginRequest(
         String username,
         String password,
         String code,
         String recaptchaToken
) {
    
}
