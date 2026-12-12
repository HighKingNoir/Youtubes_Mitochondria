package com.athena.Services;


import com.athena.Modal.Blockchain.ContractFunctionEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigInteger;

@Service
@Slf4j
@RequiredArgsConstructor
public class GasLimitService {

    // EVM Base Tx (21,000) + InterfaceModuleTest entry overhead (isAuthorizedAddress, dispatch, .call) (~7,000)
    private static final BigInteger BASE_TX_GAS = BigInteger.valueOf(28_000L);

    // Single-call constants (Includes modifier checks + validation + downstream execution)
    private static final BigInteger GAS_CREATE_AUCTION = BigInteger.valueOf(155_000L);
    private static final BigInteger GAS_ADD_CONTENT_CREATOR = BigInteger.valueOf(110_000L);
    private static final BigInteger GAS_ADD_CHANNEL = BigInteger.valueOf(135_000L);
    private static final BigInteger GAS_CHANGE_CHANNEL_NAME = BigInteger.valueOf(34_000L);

    // Per-item batch constants (Includes InterfaceModuleTest loop validation + ABI encoding + inner execution)
    private static final BigInteger PER_ITEM_RETURN_BIDS = BigInteger.valueOf(60_000L);
    private static final BigInteger PER_ITEM_SEND_MANA = BigInteger.valueOf(55_000L);
    private static final BigInteger PER_ITEM_PAY_FOR_CONTENT = BigInteger.valueOf(60_000L);
    private static final BigInteger PER_ITEM_SEND_REFUND = BigInteger.valueOf(65_000L);
    private static final BigInteger PER_ITEM_WALLET_OR_RANK_UPDATE = BigInteger.valueOf(20_000L);
    private static final BigInteger PER_ITEM_SET_NOT_PURCHASABLE = BigInteger.valueOf(20_000L);
    private static final BigInteger PER_ITEM_UPDATE_VIEWERS = BigInteger.valueOf(20_000L);
    private static final BigInteger PER_ITEM_SEND_WEEKLY_MANA = BigInteger.valueOf(45_000L);
    private static final BigInteger PER_ITEM_WATCH_NOW_PAY_LATER = BigInteger.valueOf(190_000L);
    private static final BigInteger PER_ITEM_WNPL_PAYMENT = BigInteger.valueOf(37_500L);
    private static final BigInteger PER_ITEM_WNPL_REFUND = BigInteger.valueOf(75_000L);

    public BigInteger getGasLimit(ContractFunctionEnum contractFunctionEnum, Integer batchCount) {
        if (contractFunctionEnum == null) {
            throw new IllegalArgumentException("contractFunctionEnum can not be null");
        }

        BigInteger count = (batchCount == null || batchCount <= 0)
                ? BigInteger.ONE
                : BigInteger.valueOf(batchCount);

        return switch (contractFunctionEnum) {
            // --- Single Execution Functions ---
            case CreateNewAuction, ReactivateAuction -> GAS_CREATE_AUCTION;
            case AddContentCreator -> GAS_ADD_CONTENT_CREATOR;
            case AddChannel -> GAS_ADD_CHANNEL;
            case ChangeChannelName -> GAS_CHANGE_CHANNEL_NAME;

            // --- Batch Execution Functions (Base Overhead + Per-Item Execution) ---
            case ReturnBids -> calculateBatchGas(PER_ITEM_RETURN_BIDS, count);
            case SendMana -> calculateBatchGas(PER_ITEM_SEND_MANA, count);
            case PayForContent -> calculateBatchGas(PER_ITEM_PAY_FOR_CONTENT, count);
            case SendRefundPayment -> calculateBatchGas(PER_ITEM_SEND_REFUND, count);
            case UpdatePersonalWallet, IncreaseCreatorRank -> calculateBatchGas(PER_ITEM_WALLET_OR_RANK_UPDATE, count);
            case SetAuctionToNotPurchasable -> calculateBatchGas(PER_ITEM_SET_NOT_PURCHASABLE, count);
            case UpdateAverageWeeklyViewers -> calculateBatchGas(PER_ITEM_UPDATE_VIEWERS, count);
            case SendWeeklyMana -> calculateBatchGas(PER_ITEM_SEND_WEEKLY_MANA, count);
            case WatchNowPayLater -> calculateBatchGas(PER_ITEM_WATCH_NOW_PAY_LATER, count);
            case WatchNowPayLaterPayment -> calculateBatchGas(PER_ITEM_WNPL_PAYMENT, count);
            case SendWatchNowPayLaterRefundPayment -> calculateBatchGas(PER_ITEM_WNPL_REFUND, count);

        };
    }

    private BigInteger calculateBatchGas(BigInteger perItemGas, BigInteger batchSize) {
        return BASE_TX_GAS.add(perItemGas.multiply(batchSize));
    }
}
