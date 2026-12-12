package com.athena.Services;



import com.athena.DTO.DashboardChangesRecord;
import com.athena.DTO.DashboardChartInfo;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.User.Users;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;


@Service
@Slf4j
@AllArgsConstructor
public class DashboardService {
    private final JwtService jwtService;
    private final MongoDBService mongoDBService;

    public List<DashboardChartInfo> getYearChartData(String JWT) {
        Instant currentInstant = Instant.now();

        Query contentQuery = new Query(Criteria.where("creatorId").is(jwtService.extractUserId(JWT)));
        contentQuery.fields().include("_id");
        List<String> contentIds = mongoDBService.find(contentQuery, Content.class)
                .stream().map(Content::getContentId).toList();

        Instant overallStart = currentInstant.minus(12L * 31, ChronoUnit.DAYS);

        Query paymentQuery = new Query(
                Criteria.where("contentId").in(contentIds)
                        .and("status").in(Arrays.asList(PaymentEnum.PendingPurchase, PaymentEnum.Purchased))
                        .and("paymentDate").gte(overallStart).lte(currentInstant)
        );
        paymentQuery.fields().include("paymentDate").include("manaToCreator");

        List<Payment> payments = mongoDBService.find(paymentQuery, Payment.class);

        List<DashboardChartInfo> chartData = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Instant endDate = currentInstant.minus(i * 31L, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(31, ChronoUnit.DAYS);

            BigDecimal totalManaAmount = payments.stream()
                    .filter(payment -> !payment.getPaymentDate().isBefore(startDate) && !payment.getPaymentDate().isAfter(endDate))
                    .map(Payment::getManaToCreator)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            var month = endDate.atZone(ZoneOffset.UTC).getMonth().name();
            if (month.length() > 4) {
                month = month.substring(0, 3);
            }
            chartData.add(new DashboardChartInfo(month, totalManaAmount));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public List<DashboardChartInfo> getMonthChartData(String JWT) {
        Instant currentInstant = Instant.now();

        Query contentQuery = new Query(Criteria.where("creatorId").is(jwtService.extractUserId(JWT)));
        contentQuery.fields().include("_id");
        List<String> contentIds = mongoDBService.find(contentQuery, Content.class)
                .stream().map(Content::getContentId).toList();

        Instant overallStart = currentInstant.minus(4L * 7, ChronoUnit.DAYS);

        Query paymentQuery = new Query(
                Criteria.where("contentId").in(contentIds)
                        .and("status").in(Arrays.asList(PaymentEnum.PendingPurchase, PaymentEnum.Purchased))
                        .and("paymentDate").gte(overallStart).lte(currentInstant)
        );
        paymentQuery.fields().include("paymentDate").include("manaToCreator");

        List<Payment> payments = mongoDBService.find(paymentQuery, Payment.class);
        List<DashboardChartInfo> chartData = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Instant endDate = currentInstant.minus(i * 7, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(7, ChronoUnit.DAYS);

            BigDecimal totalManaAmount = payments.stream()
                    .filter(payment -> !payment.getPaymentDate().isBefore(startDate) && !payment.getPaymentDate().isAfter(endDate))
                    .map(Payment::getManaToCreator)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            chartData.add(new DashboardChartInfo(
                    endDate.atZone(ZoneOffset.UTC).getMonthValue() + "/" + endDate.atZone(ZoneOffset.UTC).getDayOfMonth(), // Use month name as label
                    totalManaAmount
            ));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public List<DashboardChartInfo> getWeekChartData(String JWT) {
        Instant currentInstant = Instant.now();

        Query contentQuery = new Query(Criteria.where("creatorId").is(jwtService.extractUserId(JWT)));
        contentQuery.fields().include("_id");
        List<String> contentIds = mongoDBService.find(contentQuery, Content.class)
                .stream().map(Content::getContentId).toList();

        Instant overallStart = currentInstant.minus(7, ChronoUnit.DAYS);

        Query paymentQuery = new Query(
                Criteria.where("contentId").in(contentIds)
                        .and("status").in(Arrays.asList(PaymentEnum.PendingPurchase, PaymentEnum.Purchased))
                        .and("paymentDate").gte(overallStart).lte(currentInstant)
        );
        paymentQuery.fields().include("paymentDate").include("manaToCreator");
        List<Payment> payments = mongoDBService.find(paymentQuery, Payment.class);
        List<DashboardChartInfo> chartData = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Instant endDate = currentInstant.minus(i, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(1, ChronoUnit.DAYS);

            BigDecimal totalManaAmount = payments.stream()
                    .filter(payment -> !payment.getPaymentDate().isBefore(startDate) && !payment.getPaymentDate().isAfter(endDate))
                    .map(Payment::getManaToCreator)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            chartData.add(new DashboardChartInfo(
                    endDate.atZone(ZoneOffset.UTC).getMonthValue() + "/" + endDate.atZone(ZoneOffset.UTC).getDayOfMonth(), // Use month name as label
                    totalManaAmount
            ));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public DashboardChangesRecord getDashboardChanges(String JWT) {
        String userId = jwtService.extractUserId(JWT);
        Instant currentDate = Instant.now();
        Instant weekAgo = currentDate.minus(7, ChronoUnit.DAYS);
        Instant twoWeeksAgo = currentDate.minus(14, ChronoUnit.DAYS);
        LocalDate today = LocalDate.now();

        // One query covers: mana's contentIds, hype/video windows, top5, and upcoming
        Query contentQuery = new Query(Criteria.where("creatorId").is(userId));
        contentQuery.fields()
                .include("_id").include("createdDate").include("hype")
                .include("releaseDate").include("thumbnail")
                .include("contentName").include("contentType");
        List<Content> allContent = mongoDBService.find(contentQuery, Content.class);

        List<String> contentIds = allContent.stream().map(Content::getContentId).toList();

        // --- Mana ---
        Query paymentQuery = new Query(
                Criteria.where("contentId").in(contentIds)
                        .and("status").in(Arrays.asList(PaymentEnum.PendingPurchase, PaymentEnum.Purchased))
                        .and("paymentDate").gte(twoWeeksAgo).lte(currentDate)
        );
        paymentQuery.fields().include("paymentDate").include("manaToCreator");
        List<Payment> payments = mongoDBService.find(paymentQuery, Payment.class);

        BigDecimal totalManaThisWeek = payments.stream()
                .filter(p -> !p.getPaymentDate().isBefore(weekAgo) && !p.getPaymentDate().isAfter(currentDate))
                .map(Payment::getManaToCreator)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalManaLastWeek = payments.stream()
                .filter(p -> !p.getPaymentDate().isBefore(twoWeeksAgo) && p.getPaymentDate().isBefore(weekAgo))
                .map(Payment::getManaToCreator)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal manaPercentageChange = calculatePercentageChange(totalManaThisWeek, totalManaLastWeek);

        // --- Hype ---
        BigDecimal totalHypeThisWeek = allContent.stream()
                .filter(c -> !c.getCreatedDate().isBefore(weekAgo) && !c.getCreatedDate().isAfter(currentDate))
                .map(Content::getHype)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalHypeLastWeek = allContent.stream()
                .filter(c -> !c.getCreatedDate().isBefore(twoWeeksAgo) && c.getCreatedDate().isBefore(weekAgo))
                .map(Content::getHype)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal hypePercentageChange = calculatePercentageChange(totalHypeThisWeek, totalHypeLastWeek);

        // --- Videos ---
        long totalVideosThisWeek = allContent.stream()
                .filter(c -> !c.getCreatedDate().isBefore(weekAgo) && !c.getCreatedDate().isAfter(currentDate))
                .count();
        long totalVideosLastWeek = allContent.stream()
                .filter(c -> !c.getCreatedDate().isBefore(twoWeeksAgo) && c.getCreatedDate().isBefore(weekAgo))
                .count();
        BigDecimal videoPercentageChange = calculatePercentageChange(
                BigDecimal.valueOf(totalVideosThisWeek), BigDecimal.valueOf(totalVideosLastWeek));

        // --- Top 5 by hype ---
        List<Content> top5Videos = allContent.stream()
                .sorted(Comparator.comparing(Content::getHype, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .toList();

        // --- Upcoming, soonest first ---
        List<Content> upcomingVideos = allContent.stream()
                .filter(c -> c.getReleaseDate() != null && !c.getReleaseDate().isBefore(today))
                .sorted(Comparator.comparing(Content::getReleaseDate))
                .limit(5)
                .toList();

        return new DashboardChangesRecord(
                totalManaThisWeek,
                manaPercentageChange,
                totalHypeThisWeek,
                hypePercentageChange,
                totalVideosThisWeek,
                videoPercentageChange,
                top5Videos,
                upcomingVideos
        );
    }

    private BigDecimal calculatePercentageChange(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

}
