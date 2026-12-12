package com.athena.DTO;

public record ApprovedChannelRecord(
        String channelId,
        String ownerId,
        String transactionHash
) {
}
