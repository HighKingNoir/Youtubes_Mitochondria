// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

import {IERC20} from "@openzeppelin/contracts/token/ERC20/IERC20.sol";
import {AggregatorV3Interface} from "@chainlink/contracts/src/v0.8/interfaces/AggregatorV3Interface.sol";
import "@openzeppelin/contracts/utils/ReentrancyGuard.sol";

contract WarChestService is ReentrancyGuard{
    IERC20 immutable POLYGON_MANA;
    address immutable NoirelicWallet;
    address immutable channelServiceAddress;
    AggregatorV3Interface immutable priceFeed = AggregatorV3Interface(0xA1CbF3Fe43BC3501e3Fc4b573e822c70e76A7512);
    
    mapping(address => bool) public allowedAddresses;
    mapping(string userId => ContentCreator) public findContentCreatorById;
    mapping(string contentId => mapping(string channelId => uint256 balance)) public findBalance;
    
    uint256 public basePay;
    string[] public listOfContentCreatorsIds;

    uint256 constant testManaPrice = 7398098;

    event ContentCreatorAdded(string _userId, address indexed personalWallet, uint8 indexed rank);
    event WeeklyManaSent(string _userId, address indexed wallet, uint256 indexed amountSent);
    event PaymentReceived(string contentCreatorId, string _contentId, string _channelId, uint256 indexed _amount);
    event PaymentReturned(string contentCreatorId, string _contentId, string _channelId, uint256 indexed _amount);
    event PersonalWalletUpdated(string _userId, address indexed newPersonalWallet);
    event ManaWithdrawal(string _userId, address indexed wallet, uint256 indexed amountWithdrew);
    event CreatorRankIncreased(string _userId, uint8 indexed rank);

    struct ContentCreator {
        address personalWallet;
        int256 balance;
        uint8 rank;
    }

    struct RefundRequest {
        string contentCreatorId;
        string contentId;
        string channelId;
    }

    struct WalletUpdate {
        string userId;
        address newPersonalWallet;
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
        
    constructor(address payable _channelServiceAddress, address tokenAddress) {
        NoirelicWallet = msg.sender;
        POLYGON_MANA = IERC20(tokenAddress);
        channelServiceAddress = _channelServiceAddress;
        basePay = 750;
        allowedAddresses[NoirelicWallet] = true;
        allowedAddresses[channelServiceAddress] = true;
    }

    receive() external payable {}

    fallback() external payable {
        revert("Fallback rejected");
    }

    
    function addContentCreator(
        string calldata _userId, 
        address _personalWallet, 
        uint8 _rank
    ) external isOverseer {
        ContentCreator storage newCreator = findContentCreatorById[_userId];
        if(newCreator.rank != 0) revert("Content Creator Already Exists");
        if(_rank == 0) revert("Rank cannot be 0"); 
        if(_rank > 11) revert("Rank cannot be greater than 11");  

        newCreator.personalWallet = _personalWallet;
        newCreator.rank = _rank;
        
        listOfContentCreatorsIds.push(_userId);
        emit ContentCreatorAdded(_userId, _personalWallet, _rank);
    }

    function receivePayments(WarChestPayment[] calldata _payments) external isOverseer {
        uint256 length = _payments.length;

        for (uint256 i = 0; i < length; ) {
            WarChestPayment calldata payment = _payments[i];
            string calldata creatorId = payment.contentCreatorId;
            string calldata contentId = payment.contentId;
            string calldata channelId = payment.channelId;
            uint256 amount = payment.amount;


            if (findBalance[contentId][channelId] == 0) {
                findContentCreatorById[creatorId].balance += int256(amount);
                findBalance[contentId][channelId] = amount;
                emit PaymentReceived(creatorId, contentId, channelId, amount);
            }

            unchecked { ++i; }
        }
    }
    
    function sendRefundPayments(RefundRequest[] calldata _requests) external isOverseer nonReentrant {
        uint256 length = _requests.length;
        uint256 totalRefundAmount = 0;

        ChannelRefund[] memory channelRefunds = new ChannelRefund[](length);
        uint256 validCount = 0;

        for (uint256 i = 0; i < length; ) {
            RefundRequest calldata request = _requests[i];
            string calldata creatorId = request.contentCreatorId;
            string calldata contentId = request.contentId;
            string calldata channelId = request.channelId;

            uint256 refundAmount = findBalance[contentId][channelId];

            if (refundAmount > 0) {
                findBalance[contentId][channelId] = 0;
                findContentCreatorById[creatorId].balance -= int256(refundAmount);
                totalRefundAmount += refundAmount;

                channelRefunds[validCount] = ChannelRefund({
                    channelId: channelId,
                    amount: refundAmount
                });
                validCount++;

                emit PaymentReturned(creatorId, contentId, channelId, refundAmount);
            }

            unchecked { ++i; }
        }

        if (totalRefundAmount > 0) {
            ChannelRefund[] memory trimmedRefunds = new ChannelRefund[](validCount);
            if (validCount == length) {
                trimmedRefunds = channelRefunds;
            } else {
                trimmedRefunds = new ChannelRefund[](validCount);
                for (uint256 j = 0; j < validCount; ) {
                    trimmedRefunds[j] = channelRefunds[j];
                    unchecked { ++j; }
                }
            }

            if (!POLYGON_MANA.transfer(channelServiceAddress, totalRefundAmount)) revert("Mana to Channel Failed");

            (bool callToChannelAddress, ) = channelServiceAddress.call(
                abi.encodeWithSignature("receiveRefundPayments((string,uint256)[])", trimmedRefunds)
            );
            if (!callToChannelAddress) revert("Call to Channel Failed");
        }
    }

    function sendWatchNowPayLaterRefundPayments(RefundRequest[] calldata _requests) external isOverseer nonReentrant {
        uint256 length = _requests.length;
        uint256 totalRefundAmount = 0;

        WatchNowPayLaterRefund[] memory channelRefunds = new WatchNowPayLaterRefund[](length);
        uint256 validCount = 0;

        for (uint256 i = 0; i < length; ) {
            RefundRequest calldata request = _requests[i];
            string calldata creatorId = request.contentCreatorId;
            string calldata contentId = request.contentId;
            string calldata channelId = request.channelId;

            uint256 refundAmount = findBalance[contentId][channelId];

            if (refundAmount > 0) {
                findBalance[contentId][channelId] = 0;
                findContentCreatorById[creatorId].balance -= int256(refundAmount);
                totalRefundAmount += refundAmount;

                channelRefunds[validCount] = WatchNowPayLaterRefund({
                    channelId: channelId,
                    contentId: contentId,
                    amount: refundAmount
                });
                validCount++;

                emit PaymentReturned(creatorId, contentId, channelId, refundAmount);
            }

            unchecked { ++i; }
        }

        if (totalRefundAmount > 0) {
            WatchNowPayLaterRefund[] memory refundsToPass;
            if (validCount == length) {
                refundsToPass = channelRefunds;
            } else {
                refundsToPass = new WatchNowPayLaterRefund[](validCount);
                for (uint256 j = 0; j < validCount; ) {
                    refundsToPass[j] = channelRefunds[j];
                    unchecked { ++j; }
                }
            }

            if (!POLYGON_MANA.transfer(channelServiceAddress, totalRefundAmount)) revert("Mana to Channel failed");

            (bool callToChannelAddress, ) = channelServiceAddress.call(
                abi.encodeWithSignature(
                    "receiveWatchNowPayLaterRefundPayments((string,string,uint256)[])", 
                    refundsToPass
                )
            );
            if (!callToChannelAddress) revert("Call to Channel Failed");
        }
    }
    
    function updatePersonalWallets(WalletUpdate[] calldata _updates) external isOverseer {
        uint256 length = _updates.length;
        for (uint256 i = 0; i < length; ) {
            WalletUpdate calldata update = _updates[i];
            string calldata userId = update.userId;
            address newWallet = update.newPersonalWallet;

            findContentCreatorById[userId].personalWallet = newWallet;
            emit PersonalWalletUpdated(userId, newWallet);

            unchecked { ++i; }
        }
    }
    
    function increaseCreatorRanks(string[] calldata _userIds) external isOverseer {
        uint256 length = _userIds.length;
        for (uint256 i = 0; i < length; ) {
            string calldata userId = _userIds[i];
            ContentCreator storage creator = findContentCreatorById[userId];

            if (creator.rank < 11) {
                creator.rank += 1;
                emit CreatorRankIncreased(userId, creator.rank);
            }

            unchecked { ++i; }
        }
    }
    
    function userWithdraw(
        string calldata _userId,
        uint256 _manaAmountInWei
    ) external nonReentrant {
        ContentCreator storage contentCreator = findContentCreatorById[_userId];
        if(getManaAmountInUSD(_manaAmountInWei) < (1 * 1e18)) revert("Must be at least $1"); 
        if(contentCreator.balance < int256(_manaAmountInWei)) revert("The amount entered exceeds your balance");
        if(msg.sender != contentCreator.personalWallet) revert("Must call from your address on file");
        if(contentCreator.rank == 1) revert("Must be at least rank 2");
        
        contentCreator.balance -= int256(_manaAmountInWei);
        uint256 manaSentToNoirelicWallet = _manaAmountInWei / 10; 
        uint256 manaSentToCreator = _manaAmountInWei - manaSentToNoirelicWallet; 

        if(!POLYGON_MANA.transfer(contentCreator.personalWallet, manaSentToCreator)) revert("Mana To Creator Failed");
        if(!POLYGON_MANA.transfer(NoirelicWallet, manaSentToNoirelicWallet)) revert("Mana To Noirelic Failed");
        emit ManaWithdrawal(_userId, contentCreator.personalWallet, manaSentToCreator);
    }

    function sendWeeklyMana(string[] calldata _userIds) external isOverseer nonReentrant {
        uint256 length = _userIds.length;
        for (uint256 i = 0; i < length; ) {
            _processWeeklyMana(_userIds[i]);
            unchecked { ++i; }
        }
    }

    function _processWeeklyMana(string calldata _userId) internal {
        ContentCreator storage contentCreator = findContentCreatorById[_userId];
        if (contentCreator.balance <= 0) return; 

        int256 userBalanceInDollars = getManaBalanceInUSD(contentCreator.balance);
        uint256 dollarAmountToSend = (1 << (contentCreator.rank - 1)) * basePay * 1e18;
        uint256 currentPrice = getManaPrice();

        if (userBalanceInDollars > int256(dollarAmountToSend)) {
            uint256 manaAmountToSend = (dollarAmountToSend * 1e8) / currentPrice;
            contentCreator.balance -= int256(manaAmountToSend);
            if(!POLYGON_MANA.transfer(contentCreator.personalWallet, manaAmountToSend)) revert("Mana to Creator failed");
            emit WeeklyManaSent(_userId, contentCreator.personalWallet, manaAmountToSend);
        } else {
            uint256 remainingBalance = uint256(contentCreator.balance);
            contentCreator.balance = 0;
            if(!POLYGON_MANA.transfer(contentCreator.personalWallet, remainingBalance)) revert("Mana to Creator failed");
            emit WeeklyManaSent(_userId, contentCreator.personalWallet, remainingBalance);
        }
    }

    function raiseBasePay(uint256 _newBasePay) external {
        if(msg.sender != NoirelicWallet) revert("This function can only be called by Noirelic Wallet");
        if(basePay >= _newBasePay) revert("New base pay must be greater than previous base pay");

        basePay = _newBasePay;
    }

    function getCreatorsBalance(string calldata _userId) external view returns (int256) {
        return findContentCreatorById[_userId].balance;
    }

    function getContentCreatorsPaginated(
        uint256 offset,
        uint256 limit
    ) external view returns (ContentCreator[] memory page, uint256 total) {
        total = listOfContentCreatorsIds.length;

        if (offset >= total || limit == 0) {
            return (new ContentCreator[](0), total);
        }

        uint256 end = offset + limit;
        if (end > total) end = total;

        uint256 resultSize = end - offset;
        page = new ContentCreator[](resultSize);

        for (uint256 i = 0; i < resultSize; ) {
            string memory currentId = listOfContentCreatorsIds[offset + i];
            page[i] = findContentCreatorById[currentId];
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

    function getManaBalanceInUSD(
        int256 manaBalance
    ) public view returns (int256) {
        int256 manaPrice = int256(getManaPrice()) * 1e10; 
        int256 manaAmountInUsd = (manaPrice * manaBalance) / 1e18;
        return manaAmountInUsd;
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
    
    modifier isOverseer() {
        if(!allowedAddresses[msg.sender]) revert("This function can only be called by an Allowed Address");
        _;
    }
}