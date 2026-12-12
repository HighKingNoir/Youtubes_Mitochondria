package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


public record GoogleLoginRequest(
        String googleJWT,
        String code
) {

}
