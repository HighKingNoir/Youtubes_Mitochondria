package com.athena.DTO;




import java.math.BigDecimal;

public record AdminDashboardChartInfo(
        String label,
        BigDecimal manaValue,
        BigDecimal expenses
) {

}
