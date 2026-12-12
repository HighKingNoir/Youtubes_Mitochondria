package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Builder
public record DashboardChartInfo(
        String label,
        BigDecimal value
) {

}
