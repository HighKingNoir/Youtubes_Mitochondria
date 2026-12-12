package com.athena.Modal.WatchNowPayLater;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
@CompoundIndex(name = "channelId_contentID_idx", def = "{'channelId': 1, 'contentID': 1}")
public class WatchNowPayLater {
    @Id
    private String watchNowPlayLaterId;
    private WatchNowPayLaterEnum watchNowPayLaterEnum;
    private String contentID;
    private BigDecimal manaIncrements;
    private int paymentsLeft;

    @Indexed(name = "nextPaymentDate_index")
    private Instant nextPaymentDate;

    private String channelId;
}
