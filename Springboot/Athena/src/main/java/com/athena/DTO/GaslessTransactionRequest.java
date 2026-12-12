package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GaslessTransactionRequest {
    private String userAddress;
    private String channelId;
    private String userId;
    private String contentId;
    private String signature;
    private String deadline;
    private List<CallDto> calls;
    private AuthorizationDto authorization; // Can be null for pre-upgraded EOAs

    @Data
    public static class CallDto {
        private String to;
        private String value;
        private String data;
    }

    @Data
    public static class AuthorizationDto {
        private String contractAddress;
        private String nonce;
        private String chainId;
        private String r;
        private String s;
        private String yParity;
    }
}
