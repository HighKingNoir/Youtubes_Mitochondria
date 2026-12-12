// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

import {IERC20} from "@openzeppelin/contracts/token/ERC20/IERC20.sol";
import {AggregatorV3Interface} from "@chainlink/contracts/src/v0.8/interfaces/AggregatorV3Interface.sol";
import "@openzeppelin/contracts/utils/ReentrancyGuard.sol";

contract AuctionService is ReentrancyGuard{
    IERC20 immutable POLYGON_MANA;
    address immutable NoirelicWallet;
    AggregatorV3Interface immutable priceFeed = AggregatorV3Interface(0xA1CbF3Fe43BC3501e3Fc4b573e822c70e76A7512);
    
    mapping(string => uint256) public auctionEpoch;
    mapping(address => bool) public allowedAddresses;
    mapping(string contentId => uint256) public activeRegistry;
    mapping(string contentId => Auction) public findAuctionByContentId;
    mapping(string => mapping(uint256 => string[])) public auctionBidders;
    mapping(string => mapping(uint256 => mapping(string => uint256))) public bidderIndex;
    mapping(string => mapping(uint256 => mapping(string => Bid))) public findBidByContentIdAndUserId;

    string[] public activeAuctions; 

    uint256 constant testManaPrice = 7398098;

    event NewAuction(string creatorId, uint256 indexed maxWinners, uint256 indexed minEntryCost, address indexed creatorAddress);
    event AuctionReactivated(string creatorId, uint256 indexed maxWinners, uint256 indexed minEntryCost, address indexed creatorAddress);
    event BidPlaced(string contentId, string userId, address indexed userAddress, uint256 indexed manaAmountInWei);
    event BidRaised(string contentId, string userId, address indexed userAddress, uint256 indexed manaAmountInWei);
    event BidCancelled(string contentId, string userId, address indexed userAddress, uint256 indexed manaAmountInWei);
    event BidReturned(string contentId, string userId, address indexed userAddress, uint256 indexed manaAmountInWei);
    event ManaSentToCreator(string contentId, uint256 indexed manaAmountInWei);

    struct Bid {
        address bidAddress;
        string userId;
        uint256 amount;
    }

    struct Auction {
        uint256 maxWinners;
        uint256 minEntryCost;
        bool isPurchasable;
        address creatorAddress;
        uint256 totalBalance;
    }

    struct ReturnBidsRequest {
        string contentId;
        string[] userIds;
    }
    
    constructor(address tokenAddress) {
        POLYGON_MANA = IERC20(tokenAddress);
        NoirelicWallet = msg.sender;
        allowedAddresses[NoirelicWallet] = true;
    }

    receive() external payable {}

    fallback() external payable {
        revert("Invalid call");
    }

    function createNewAuction(
        string calldata _contentId,
        uint256 _maxWinners,
        uint256 _minEntryCost,
        address _creatorAddress
    ) external isOverseer {
        if (activeRegistry[_contentId] != 0) revert("Auction for this content is already active");
    
        Auction storage newAuction = findAuctionByContentId[_contentId];
        newAuction.maxWinners = _maxWinners;
        newAuction.minEntryCost = _minEntryCost;
        newAuction.isPurchasable = true;
        newAuction.creatorAddress = _creatorAddress;

        activeAuctions.push(_contentId);
        activeRegistry[_contentId] = activeAuctions.length;
        emit NewAuction(_contentId, _maxWinners, _minEntryCost, _creatorAddress);
    }

    function placeBid(
        string calldata _contentId,
        string calldata _userId,
        uint256 _manaAmountInWei
    ) external nonReentrant {
        Auction storage auction = findAuctionByContentId[_contentId];
        uint256 epoch = auctionEpoch[_contentId];
        if(!auction.isPurchasable) revert("Cannot place bid because this auction is no longer active");
        if(getManaAmountInUSD(_manaAmountInWei) < (auction.minEntryCost * 1e18)) revert("Bid must exceed minimum entry cost");
        if(findBidByContentIdAndUserId[_contentId][epoch][_userId].amount != 0) revert("Bid has already been placed and must be raised");

        if(!POLYGON_MANA.transferFrom(msg.sender, address(this), _manaAmountInWei)) revert("Failed to send mana");

        auction.totalBalance += _manaAmountInWei;
        findBidByContentIdAndUserId[_contentId][epoch][_userId] = Bid(msg.sender, _userId, _manaAmountInWei);

        auctionBidders[_contentId][epoch].push(_userId);
        bidderIndex[_contentId][epoch][_userId] = auctionBidders[_contentId][epoch].length - 1;

        emit BidPlaced(_contentId, _userId, msg.sender, _manaAmountInWei);
    }

    function raiseBid(
        string calldata _contentId,
        string calldata _userId,
        uint256 _manaAmountInWei
    ) external nonReentrant {
        uint256 epoch = auctionEpoch[_contentId];
        Bid storage bid = findBidByContentIdAndUserId[_contentId][epoch][_userId];
        Auction storage auction = findAuctionByContentId[_contentId];
        
        if(bid.amount == 0) revert("Bid must be placed before you can raise it");
        if(!auction.isPurchasable) revert("This auction is no longer active");
        if(getManaAmountInUSD(_manaAmountInWei) < (5 * 1e18)) revert("Bid raise must be at least $5");

        if(!POLYGON_MANA.transferFrom(msg.sender, address(this), _manaAmountInWei)) revert("Failed to send mana");

        auction.totalBalance += _manaAmountInWei;
        bid.amount += _manaAmountInWei;
        emit BidRaised(_contentId, _userId, msg.sender, bid.amount);
    }

    function cancelBid(
        string calldata _contentId,
        string calldata _userId
    ) external nonReentrant {
        uint256 epoch = auctionEpoch[_contentId];
        Auction storage auction = findAuctionByContentId[_contentId];
        Bid storage bid = findBidByContentIdAndUserId[_contentId][epoch][_userId];
        
        if(bid.amount == 0) revert("Bid was already cancelled");
        if(!auction.isPurchasable) revert("This auction is no longer active");
        if(msg.sender != bid.bidAddress) revert("Request must come from the address that placed the first bid");

        uint256 amountToSend = bid.amount;
        delete findBidByContentIdAndUserId[_contentId][epoch][_userId];
        auction.totalBalance -= amountToSend;

        removeBidder(_contentId, _userId, epoch);

        if(!POLYGON_MANA.transfer(msg.sender, amountToSend)) revert("Failed to return mana");
        emit BidCancelled(_contentId, _userId, msg.sender, amountToSend);
    }

    function returnBids(
        ReturnBidsRequest[] calldata _requests
    ) external isOverseer nonReentrant {
        uint256 requestLength = _requests.length;
        for (uint256 i = 0; i < requestLength; ) {
            ReturnBidsRequest calldata request = _requests[i];
            string calldata contentId = request.contentId;

            uint256 epoch = auctionEpoch[contentId];
            Auction storage auction = findAuctionByContentId[contentId];
            uint256 userlength = request.userIds.length;
            uint256 totalReturned = 0;

            for (uint256 j = 0; j < userlength; ) {
                string calldata userId = request.userIds[j];
                Bid storage bid = findBidByContentIdAndUserId[contentId][epoch][userId];

                if (bid.amount > 0) {
                    uint256 amountToReturn = bid.amount;
                    address bidderAddress = bid.bidAddress;

                    unchecked {
                        totalReturned += amountToReturn;
                    }

                    delete findBidByContentIdAndUserId[contentId][epoch][userId];
                    removeBidder(contentId, userId, epoch);

                    if (!POLYGON_MANA.transfer(bidderAddress, amountToReturn)) revert("Failed to return mana");
                    emit BidReturned(contentId, userId, bidderAddress, amountToReturn);
                }

                unchecked { ++j; }
            }

            if (totalReturned > 0) {
                auction.totalBalance -= totalReturned;
            }

            unchecked { ++i; }
        }
    }

    function setAuctionToNotPurchasable(string[] calldata _contentIds) external isOverseer {
        uint256 length = _contentIds.length;
        for (uint256 i = 0; i < length; ) {
            findAuctionByContentId[_contentIds[i]].isPurchasable = false;
            unchecked { ++i; }
        }
    }

    function reactivateAuction(
        string calldata _contentId,
        uint256 _maxWinners,
        uint256 _minEntryCost,
        address _creatorAddress
    ) external isOverseer {
        if(activeRegistry[_contentId] != 0) revert("Auction for this content is already active");

        ++auctionEpoch[_contentId];

        Auction storage newAuction = findAuctionByContentId[_contentId];
        newAuction.maxWinners = _maxWinners;
        newAuction.minEntryCost = _minEntryCost;
        newAuction.isPurchasable = true;
        newAuction.creatorAddress = _creatorAddress;

        activeAuctions.push(_contentId);
        activeRegistry[_contentId] = activeAuctions.length;
        emit AuctionReactivated(_contentId, _maxWinners, _minEntryCost, _creatorAddress);
    }

    function sendMana(string[] calldata _contentIds) external isOverseer nonReentrant {
        uint256 length = _contentIds.length;
        uint256 totalCompanyMana = 0;
        for (uint256 i = 0; i < length; ) {
            string calldata contentId = _contentIds[i];
            uint256 registryValue = activeRegistry[contentId];
            if (registryValue != 0) {
                Auction storage auction = findAuctionByContentId[contentId];
                if (!auction.isPurchasable) {
                    uint256 indexToRemove = registryValue - 1;
                    uint256 lastIndex = activeAuctions.length - 1;
                    if (indexToRemove != lastIndex) {
                        string memory lastContentId = activeAuctions[lastIndex];
                        activeAuctions[indexToRemove] = lastContentId;
                        activeRegistry[lastContentId] = indexToRemove + 1;
                    }
                    activeAuctions.pop();
                    delete activeRegistry[contentId];

                    uint256 total = auction.totalBalance;
                    uint256 manaSentToNoirelicWallet = total / 10;
                    uint256 manaSentToCreator = total - manaSentToNoirelicWallet;
                    address creator = auction.creatorAddress;

                    delete findAuctionByContentId[contentId];
                    totalCompanyMana += manaSentToNoirelicWallet;

                    if (manaSentToCreator > 0) {
                        if (!POLYGON_MANA.transfer(creator, manaSentToCreator)) revert("Mana to Creator failed");
                    }
                    emit ManaSentToCreator(contentId, manaSentToCreator);
                }
            }
            unchecked { ++i; }
        }

        if (totalCompanyMana > 0) {
            if (!POLYGON_MANA.transfer(NoirelicWallet, totalCompanyMana)) revert("Mana to Company failed");
        }
    }


    function getBalance() public view returns (uint256) {
        return POLYGON_MANA.balanceOf(address(this));
    }

    function getAuctionBidsPaginated(
        string calldata _contentId,
        uint256 offset,
        uint256 limit
    ) external view returns (Bid[] memory page, uint256 total) {
        uint256 epoch = auctionEpoch[_contentId];
        string[] storage userIds = auctionBidders[_contentId][epoch];
        total = userIds.length;

        if (offset >= total || limit == 0) {
            return (new Bid[](0), total);
        }

        uint256 end = offset + limit;
        if (end > total) end = total;

        uint256 resultSize = end - offset;
        page = new Bid[](resultSize);

        for (uint256 i = 0; i < resultSize; ) {
            page[i] = findBidByContentIdAndUserId[_contentId][epoch][userIds[offset + i]];
            unchecked { ++i; }
        }

        return (page, total);
    }

    function getActiveAuctionsPaginated(
        uint256 offset,
        uint256 limit
    ) external view returns (Auction[] memory page, uint256 total) {
        total = activeAuctions.length;

        if (offset >= total || limit == 0) {
            return (new Auction[](0), total);
        }

        uint256 end = offset + limit;
        if (end > total) end = total;
        
        uint256 resultSize = end - offset;
        page = new Auction[](resultSize);

        for (uint256 i = 0; i < resultSize; ) {
            string memory currentId = activeAuctions[offset + i];
            page[i] = findAuctionByContentId[currentId];
            unchecked { ++i; }
        }

        return (page, total);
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
        if(msg.sender != NoirelicWallet) revert("This function can only be called by Company Wallet");
        allowedAddresses[_newContractAddress] = true;
    }

    function removeOverseer(address _overseerAddress) external {
        if(msg.sender != NoirelicWallet) revert("This function can only be called by Company Wallet");
        if(!allowedAddresses[_overseerAddress]) revert("The provided address is not an active overseer");
        
        allowedAddresses[_overseerAddress] = false;
    }

    function removeBidder(
        string calldata _contentId,
        string calldata _userId,
        uint256 epoch
    ) internal {
        string[] storage bidders = auctionBidders[_contentId][epoch];
        uint256 indexToRemove = bidderIndex[_contentId][epoch][_userId];
        uint256 lastIndex = bidders.length - 1;

        if (indexToRemove != lastIndex) {
            string memory lastUserId = bidders[lastIndex];
            bidders[indexToRemove] = lastUserId;
            bidderIndex[_contentId][epoch][lastUserId] = indexToRemove;
        }

        bidders.pop();
        delete bidderIndex[_contentId][epoch][_userId];
    }

    modifier isOverseer() {
        if(!allowedAddresses[msg.sender]) revert("This function can only be called by an Allowed Addresses");
        _;
    }
}