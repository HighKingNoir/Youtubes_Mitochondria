// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

import {IERC20} from "@openzeppelin/contracts/token/ERC20/IERC20.sol";
import {AggregatorV3Interface} from "@chainlink/contracts/src/v0.8/interfaces/AggregatorV3Interface.sol";
import "@openzeppelin/contracts/utils/ReentrancyGuard.sol";

contract ChannelService is ReentrancyGuard{
    IERC20 immutable POLYGON_MANA;
    address immutable NoirelicWallet; 
    AggregatorV3Interface immutable priceFeed = AggregatorV3Interface(0xA1CbF3Fe43BC3501e3Fc4b573e822c70e76A7512);

    mapping(address => bool) public allowedAddresses;
    mapping(string channelId => Channel) public findChannelById;
    mapping(bytes32 paymentlanHash => uint256) public activeRegistry;
    mapping(string channelName => string) public getChannelIdFromChannelName;
    mapping(string channelId => mapping(string contentId => PaymentPlan)) public findPaymentPlans;
    
    address warChestAddress; 
    uint256 constant WEEK = 1 weeks;
    bool contractWarChestAddressSet;
    string[] public listOfChannelsIds;
    PaymentPlanCredentials[] public activePaymentPlans; 

    uint256 testManaPrice = 7398098;

    event ChannelAdded(string channelId, string channelName, uint256 indexed averageWeeklyViewers);
    event ChannelFunded(string channelId, address indexed funder, uint256 indexed manaAmountInWei);
    event ChannelNameChanged(string channelId, string newChannelName);
    event PayForContent(string channelId, string contentCreatorId, string contentId, uint256 indexed totalPrice);
    event WatchNowPayLater(string channelId, string contentCreatorId, string contentId, uint256 indexed totalPrice, uint8 indexed paymentIncrements);
    event RefundPayment(string channelId, uint256 indexed _refundAmount);
    event UpdatedAverageWeeklyViewers(string channelId, uint256 indexed averageWeeklyViewers);
    event WatchNowPayLaterPayment(string channelId, string contentId);

    struct PaymentPlanCredentials {
        string channelId;
        string contentId;
    }

    struct Channel {
        int256 balance;
        uint256 averageWeeklyViewers;
        string channelName;
    }

    struct PaymentPlan {
        uint256 paymentInWei;
        uint8 increments;
        uint256 lastActionTime;
    }

    struct PaymentRequest {
        string channelId;
        string contentCreatorId;
        string contentId;
        uint256 pricePerViewer;
    }

    struct WatchNowPayLaterRequest {
        string channelId;
        string contentCreatorId;
        string contentId;
        uint256 pricePerViewer;
        uint8 paymentIncrements;
    }

    struct ViewerUpdate {
        string channelId;
        uint256 newAverageWeeklyViewers;
    }

    struct ChannelRefund {
        string channelId;
        uint256 amount;
    }

    struct WatchNowPayLaterRefund {
        string channelId;
        string contentId;
        uint256 amount;
    }

    struct WarChestPayment {
        string contentCreatorId;
        string contentId;
        string channelId;
        uint256 amount;
    }

    constructor(address tokenAddress) {
        NoirelicWallet = msg.sender;
        POLYGON_MANA = IERC20(tokenAddress);
        contractWarChestAddressSet = false;
        allowedAddresses[NoirelicWallet] = true;
    }

    receive() external payable {}

    fallback() external payable {
        revert("Fallback rejected");
    }

    function setWarChestServiceAddress(address payable _warChestServiceAddress) external isOverseer {
        if(contractWarChestAddressSet) revert("WarChestService address has already been set"); 
        warChestAddress = _warChestServiceAddress;
        contractWarChestAddressSet = true;
        allowedAddresses[_warChestServiceAddress] = true;
    }

    function addChannel(
        string calldata _channelId,
        string calldata _channelName,
        uint256 _averageWeeklyViewers
    ) external isOverseer {
        Channel storage newChannel = findChannelById[_channelId];
        if(bytes(newChannel.channelName).length != 0) revert("Channel already exist");
        if(bytes(getChannelIdFromChannelName[_channelName]).length != 0) revert("Channel Name already taken");
        
        newChannel.averageWeeklyViewers = _averageWeeklyViewers;
        newChannel.channelName = _channelName;

        getChannelIdFromChannelName[_channelName] = _channelId;
        listOfChannelsIds.push(_channelId);
        emit ChannelAdded(_channelId, _channelName, _averageWeeklyViewers);
    }

    function fundChannel(
        string calldata _channelId,
        uint256 _manaAmountInWei
    ) external nonReentrant {
        if(getManaAmountInUSD(_manaAmountInWei) < (1 * 1e18)) revert("Must be at least $1");
        if(bytes(findChannelById[_channelId].channelName).length == 0) revert("Must enter a valid Channel");

        if(!POLYGON_MANA.transferFrom(msg.sender, address(this), _manaAmountInWei)) revert("Failed to send mana");

        findChannelById[_channelId].balance += int256(_manaAmountInWei);
        emit ChannelFunded(_channelId, msg.sender, _manaAmountInWei);
    }

    // _pricePerViewer is denominated using 8 decimals. For example, a price of $0.05 would be 0.05 * 10^8 = 5_000_000
    function payForContent(
        PaymentRequest[] calldata _requests
    ) external payable isOverseer nonReentrant {
        uint256 length = _requests.length;
        if (length == 0) return;

        uint256 manaPrice = getManaPrice();
        if (manaPrice == 0) revert("Invalid MANA price");
        WarChestPayment[] memory payments = new WarChestPayment[](length);

        uint256 validCount = 0;
        uint256 totalManaToWarChest = 0;
        uint256 totalManaToNoirelic = 0;

        for (uint256 i = 0; i < length; ) {
            PaymentRequest calldata request = _requests[i];
            string calldata channelId = request.channelId;
            string calldata contentId = request.contentId;
            string calldata contentCreatorId = request.contentCreatorId;
            Channel storage channel = findChannelById[channelId];

            uint256 totalPrice = (channel.averageWeeklyViewers * request.pricePerViewer * 1e18) / manaPrice;

            if (channel.balance >= int256(totalPrice)) {
                channel.balance -= int256(totalPrice);

                uint256 manaToNoirelic = totalPrice / 10;
                uint256 manaToWarChest = totalPrice - manaToNoirelic;

                totalManaToNoirelic += manaToNoirelic;
                totalManaToWarChest += manaToWarChest;

                payments[validCount] = WarChestPayment({
                    contentCreatorId: contentCreatorId,
                    contentId: contentId,
                    channelId: channelId,
                    amount: manaToWarChest
                });
                validCount++;
                emit PayForContent(channelId, contentCreatorId, contentId, totalPrice);
            }

            unchecked { ++i; }
        }

        if (validCount > 0) {
            WarChestPayment[] memory paymentsToPass;

            if (validCount == length) {
                paymentsToPass = payments;
            } else {
                paymentsToPass = new WarChestPayment[](validCount);
                for (uint256 j = 0; j < validCount; ) {
                    paymentsToPass[j] = payments[j];
                    unchecked { ++j; }
                }
            }

            if (totalManaToWarChest > 0) {
                if (!POLYGON_MANA.transfer(warChestAddress, totalManaToWarChest)) revert("Mana to WarChest Failed");
            }
            if (totalManaToNoirelic > 0) {
                if (!POLYGON_MANA.transfer(NoirelicWallet, totalManaToNoirelic)) revert("Mana to Noirelic Failed");
            }
            (bool callToWarChest, ) = warChestAddress.call(
                abi.encodeWithSignature("receivePayments((string,string,string,uint256)[])", paymentsToPass)
            );
            if (!callToWarChest) revert("Call to WarChest Failed");
        }
    } 

    // _pricePerViewer is denominated using 8 decimals. For example, a price of $0.05 would be 0.05 * 10^8 = 5_000_000
    function watchNowPayLater(
        WatchNowPayLaterRequest[] calldata _requests
    ) external isOverseer nonReentrant {
        uint256 length = _requests.length;
        if (length == 0) return;

        uint256 manaPrice = getManaPrice();
        if (manaPrice == 0) revert("Invalid MANA price");

        WarChestPayment[] memory payments = new WarChestPayment[](length);
        uint256 validCount = 0;

        uint256 totalManaToWarChest = 0;
        uint256 totalManaToNoirelic = 0;

        for (uint256 i = 0; i < length; ) {
            WatchNowPayLaterRequest calldata request = _requests[i];
            string calldata channelId = request.channelId;
            string calldata contentId = request.contentId;
            string calldata contentCreatorId = request.contentCreatorId;
            uint8 paymentIncrements = request.paymentIncrements;

            if (paymentIncrements >= 2) {
                Channel storage channel = findChannelById[channelId];
                uint256 totalPrice = (channel.averageWeeklyViewers * request.pricePerViewer * 1e18) / manaPrice;
                uint256 initialDeposit = totalPrice / paymentIncrements;

                if (channel.balance >= int256(initialDeposit)) {
                    channel.balance -= int256(initialDeposit);

                    createPaymentPlan(channelId, contentId, paymentIncrements, initialDeposit);

                    uint256 manaToNoirelic = totalPrice / 10;
                    uint256 manaToWarChest = totalPrice - manaToNoirelic;

                    totalManaToNoirelic += manaToNoirelic;
                    totalManaToWarChest += manaToWarChest;

                    payments[validCount] = WarChestPayment({
                        contentCreatorId: contentCreatorId,
                        contentId: contentId,
                        channelId: channelId,
                        amount: manaToWarChest
                    });
                    validCount++;

                    emit WatchNowPayLater(
                        channelId, 
                        contentCreatorId, 
                        contentId, 
                        totalPrice, 
                        paymentIncrements
                    );
                }
            }

            unchecked { ++i; }
        }

        if (validCount > 0) {
            WarChestPayment[] memory paymentsToPass;
            if (validCount == length) {
                paymentsToPass = payments;
            } else {
                paymentsToPass = new WarChestPayment[](validCount);
                for (uint256 j = 0; j < validCount; ) {
                    paymentsToPass[j] = payments[j];
                    unchecked { ++j; }
                }
            }

            if (totalManaToWarChest > 0) {
                if (!POLYGON_MANA.transfer(warChestAddress, totalManaToWarChest)) revert("Mana to WarChest Failed");
            }
            if (totalManaToNoirelic > 0) {
                if (!POLYGON_MANA.transfer(NoirelicWallet, totalManaToNoirelic)) revert("Mana to Noirelic Failed");
            }
            (bool callToWarChest, ) = warChestAddress.call(
                abi.encodeWithSignature("receivePayments((string,string,string,uint256)[])", paymentsToPass)
            );
            if (!callToWarChest) revert("Call to WarChest Failed");
        }
    }

    function receiveRefundPayments(ChannelRefund[] calldata _refunds) external isOverseer {
        for (uint256 i = 0; i < _refunds.length; ) {
            findChannelById[_refunds[i].channelId].balance += int256(_refunds[i].amount);
            emit RefundPayment(_refunds[i].channelId, _refunds[i].amount);

            unchecked { ++i; }
        }
    }

    function receiveWatchNowPayLaterRefundPayments(
        WatchNowPayLaterRefund[] calldata _refunds
    ) external isOverseer {
        uint256 length = _refunds.length;
        for (uint256 i = 0; i < length; ) {
            WatchNowPayLaterRefund calldata refund = _refunds[i];
            string calldata channelId = refund.channelId;
            string calldata contentId = refund.contentId;

            Channel storage channel = findChannelById[channelId];
            PaymentPlan storage paymentPlan = findPaymentPlans[channelId][contentId];
            uint256 refundAmount = refund.amount - paymentPlan.increments * paymentPlan.paymentInWei;
            channel.balance += int256(refundAmount);

            bytes32 planHash = keccak256(abi.encodePacked(channelId,contentId));
            uint256 registryValue = activeRegistry[planHash];

            if (registryValue != 0) {
                uint256 indexToRemove = registryValue - 1;
                uint256 lastIndex = activePaymentPlans.length - 1;

                if (indexToRemove != lastIndex) {
                    PaymentPlanCredentials storage lastPaymentPlan = activePaymentPlans[lastIndex];
                    bytes32 lastPaymentPlanHash = keccak256(
                        abi.encodePacked(lastPaymentPlan.channelId, lastPaymentPlan.contentId)
                    );
                    activePaymentPlans[indexToRemove] = lastPaymentPlan;
                    activeRegistry[lastPaymentPlanHash] = indexToRemove + 1;
                }

                activePaymentPlans.pop();
                delete activeRegistry[planHash];
                delete findPaymentPlans[channelId][contentId];
            }

            emit RefundPayment(channelId, refundAmount);
            unchecked { ++i; }
        }
    }

    function updateAverageWeeklyViewers(ViewerUpdate[] calldata _updates) external isOverseer {
        uint256 length = _updates.length;
        for (uint256 i = 0; i < length; ) {
            ViewerUpdate calldata update = _updates[i];
            findChannelById[update.channelId].averageWeeklyViewers = update.newAverageWeeklyViewers;

            emit UpdatedAverageWeeklyViewers(update.channelId, update.newAverageWeeklyViewers);
            unchecked { ++i; }
        }
    }

    function changeChannelName(
        string calldata _channelId,
        string calldata _newChannelName
    ) external isOverseer {
        if(bytes(getChannelIdFromChannelName[_newChannelName]).length != 0) revert("Channel name already taken");
        
        Channel storage channel = findChannelById[_channelId];
        getChannelIdFromChannelName[_newChannelName] = _channelId;
        delete getChannelIdFromChannelName[channel.channelName];
        channel.channelName = _newChannelName;
        emit ChannelNameChanged(_channelId, _newChannelName);
    }

    function watchNowPayLaterPayments(PaymentPlanCredentials[] calldata _keys) external isOverseer {
        uint256 length = _keys.length;

        for (uint256 i = 0; i < length; ) {
            PaymentPlanCredentials calldata creds = _keys[i];
            string calldata channelId = creds.channelId;
            string calldata contentId = creds.contentId;

            PaymentPlan storage paymentPlan = findPaymentPlans[channelId][contentId];
            uint256 increments = paymentPlan.increments;
            uint256 lastActionTime = paymentPlan.lastActionTime;

            if (increments > 0 && block.timestamp >= (lastActionTime + WEEK)) {
                unchecked { increments--; }
                paymentPlan.increments = uint8(increments);

                uint256 paymentInWei = paymentPlan.paymentInWei;
                findChannelById[channelId].balance -= int256(paymentInWei);

                emit WatchNowPayLaterPayment(channelId, contentId);

                if (increments == 0) {
                    bytes32 planHash = keccak256(abi.encodePacked(channelId, contentId));
                    uint256 registryValue = activeRegistry[planHash];

                    if (registryValue != 0) {
                        uint256 indexToRemove = registryValue - 1;
                        uint256 lastIndex = activePaymentPlans.length - 1;

                        if (indexToRemove != lastIndex) {
                            PaymentPlanCredentials storage lastPaymentPlan = activePaymentPlans[lastIndex];
                            bytes32 lastPaymentPlanHash = keccak256(
                                abi.encodePacked(lastPaymentPlan.channelId, lastPaymentPlan.contentId)
                            );
                            activePaymentPlans[indexToRemove] = lastPaymentPlan;
                            activeRegistry[lastPaymentPlanHash] = indexToRemove + 1;
                        }

                        activePaymentPlans.pop();
                        delete activeRegistry[planHash];
                        delete findPaymentPlans[channelId][contentId];
                    }
                } else {
                    paymentPlan.lastActionTime = lastActionTime + WEEK;
                }
            }

            unchecked { ++i; }
        }
    }

    function getChannelBalance(string calldata _channelId) public view returns (int256) {
        return findChannelById[_channelId].balance;
    }

    function getChannelsPaginated(uint256 offset, uint256 limit) external view returns (Channel[] memory page, uint256 total) {
        total = listOfChannelsIds.length;
        if (offset >= total || limit == 0) {
            return (new Channel[](0), total);
        }

        uint256 end = offset + limit;
        if (end > total) end = total;
        
        uint256 resultSize = end - offset;
        page = new Channel[](resultSize);

        for (uint256 i = 0; i < resultSize; ) {
            page[i] = findChannelById[listOfChannelsIds[offset + i]];
            unchecked { ++i; }
        }

        return (page, total);
    }

    function getBalance() public view returns (uint256) {
        return POLYGON_MANA.balanceOf(address(this));
    }

    function getManaAmountInUSD(uint256 manaAmount) public view returns (uint256) {
        uint256 manaPrice = getManaPrice() * 1e10; 
        return (manaPrice * manaAmount) / 1e18;
    }

    function getManaPrice() public view returns (uint256) {
        return testManaPrice;
        // (, int256 answer, , , ) = priceFeed.latestRoundData();
        // if(answer <= 0) revert("Oracle Malfunction");
        // return uint256(answer);
    }

    function addOverseer(address _newContractAddress) external {
        if(msg.sender != NoirelicWallet) revert("This function can only be called by Noirelic Wallet");
        allowedAddresses[_newContractAddress] = true;
    }

    function removeOverseer(address _overseerAddress) external {
        if(msg.sender != NoirelicWallet) revert("This function can only be called by Noirelic Wallet");
        if(!allowedAddresses[_overseerAddress]) revert("The provided address is not an active overseer");

        allowedAddresses[_overseerAddress] = false;
    }

    function createPaymentPlan(
        string memory _channelId,
        string memory _contentId,
        uint8 _paymentIncrements,
        uint256 _initialDeposit
    ) internal {
        bytes32 planHash = keccak256(abi.encodePacked(_channelId, _contentId));
        if (activeRegistry[planHash] != 0) revert("Payment plan is already active");
        findPaymentPlans[_channelId][_contentId] = PaymentPlan(
            _initialDeposit,
            (_paymentIncrements - 1),
            block.timestamp
        );
        activePaymentPlans.push(PaymentPlanCredentials(_channelId, _contentId));
        activeRegistry[planHash] = activePaymentPlans.length;
    }
    
    modifier isOverseer() {
        if(!allowedAddresses[msg.sender]) revert("This function can only be called by an Allowed Address");
        _;
    }

}