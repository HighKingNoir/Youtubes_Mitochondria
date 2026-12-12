package com.athena.Modal.Transactions;

import com.athena.Modal.Blockchain.ContractFunctionDetails;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
public class ReturnBidsTransaction{
        @Id
        private String transactionId;
        private String contentId;
        private List<ContractFunctionDetails> contractFunctionDetails;
}
