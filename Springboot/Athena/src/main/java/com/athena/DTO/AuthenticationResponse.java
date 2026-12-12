package com.athena.DTO;


import lombok.Builder;

@Builder
public record AuthenticationResponse(
        Boolean mfaEnabled,
        String jwtToken,
        String secretImageUri,
        String secret,
        Boolean newUser,
        Boolean invalidEmail,
        String email,
        String userId
) {
    

}
