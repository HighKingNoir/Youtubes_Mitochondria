package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
public record DateInfo(
        int year,
        int month,
        int day
) {

}
