package com.athena.Modal.Blockchain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document
public class ClientSideMultiCallPackage {
    @Id
    private String packageId;
    private byte[] functionData;
    private ContractFunctionDetails contractFunctionDetails;
    private String transactionHash;
    private PackageFailureEnum failureReason;

    @Indexed(name = "creation_date_index")
    private Instant creationDate;

    @Indexed(name = "status_index")
    private BlockchainInteractionStatusEnum status;
}
