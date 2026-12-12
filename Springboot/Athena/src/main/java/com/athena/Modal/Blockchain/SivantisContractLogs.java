package com.athena.Modal.Blockchain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document
public class SivantisContractLogs {

    @Id
    //The message ID
    private String logId;

    @Indexed(name = "creationDate_index", direction = IndexDirection.DESCENDING)
    private Instant creationDate;

    private ContractEnum contractEnum;

    private List<ContractFunctionDetails> contractFunctionDetails;

    private Map<String, List<ContractFunctionDetails>> returnBidsMapping;

    private ContractTransactionReceipt contractTransactionReceipt;

    private ContractFunctionEnum batchContractFunctionEnum;

    private BigDecimal totalManaAmount;

    private BigDecimal manaToCompany;

    private Integer transactionCount;

}
