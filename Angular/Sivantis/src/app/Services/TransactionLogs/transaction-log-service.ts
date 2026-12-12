import { Service } from '@angular/core';

export interface ContractLogs{
    
    logId: string,
    creationDate: string,
    contractEnum: string,
    contractFunctionDetails: Array<ContractFunctionDetails>
    contractTransactionReceipt:ContractTransactionReceipt;
    totalManaAmount: number | undefined;
    manaToCompany: number | undefined;
    returnBidsMapping: Map<string, Array<ContractFunctionDetails>>
    batchContractFunctionEnum: string,
    transactionCount: number
}

export interface ContractTransactionReceipt{
    transactionHash: string;
    gasUsed: number;
    revertReason: string;
    contractStatusEnum:string;
}

export interface ContractFunctionDetails{
    contentID: string;
    userID: string;
    channelId: string;
    contractFunctionEnum: string;
    manaAmount: number;
    channelOwnerId: string;
    contentPricePerPerson: number
    paymentIncrements: number
    newAverageWeeklyViewers: number;
    newPersonalWallet: string
}

@Service()
export class TransactionLogService {}
