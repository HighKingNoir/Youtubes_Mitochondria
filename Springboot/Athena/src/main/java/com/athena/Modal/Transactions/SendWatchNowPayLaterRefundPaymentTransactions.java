package com.athena.Modal.Transactions;

import com.athena.Modal.Blockchain.ContractFunctionDetails;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
public class SendWatchNowPayLaterRefundPaymentTransactions {
    @Id
    private String transactionId;
    private ContractFunctionDetails contractFunctionDetails;
}
