package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Builder
public record RecaptchaResponse(
        boolean success,
        Double score,
        String action,
        String challenge_ts,
        String hostname,
        List<String> errorCodes
) {

}

