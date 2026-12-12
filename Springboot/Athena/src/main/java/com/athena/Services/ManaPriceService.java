package com.athena.Services;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;


import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ManaPriceService {
    private final ObjectMapper objectMapper = new ObjectMapper();
    public Double latestValue;

    @Value("${spring.profiles.active}")
    private String environment;

    @Scheduled(fixedRate = 10000)
    private void getManaPrice() {
        if ("dev".equals(environment)) {
            latestValue = 0.07398098;
            return;
        }
        OkHttpClient client = new OkHttpClient.Builder().build();
        Request request = new Request.Builder()
                .url("https://api.coinbase.com/v2/prices/MANA-USD/spot")
                .method("GET", null)
                .addHeader("Content-Type", "application/json")
                .build();
        Response response;
        try {
            response = client.newCall(request).execute();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        if (response.isSuccessful() && response.body() != null) {
            JsonNode jsonResponse;
            try {
                jsonResponse = objectMapper.readTree(response.body().string());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            String amount = jsonResponse.path("data").path("amount").asString();
            latestValue = Double.valueOf(amount);
        }
    }
}
