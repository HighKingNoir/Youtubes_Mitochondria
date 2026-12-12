// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

error InvalidBSONObjectId(string errorMessage);

contract InterfaceModuleTest{    
    address immutable YouTubeWallet; 
    address immutable AuctionAddress;
    address immutable ChannelAddress;
    address immutable WarChestAddress;

    mapping(address => string) public addressAuthorizationKey;
    mapping(string contentId => string) public auctionAccessKey;
    mapping(string channelId => string) public channelAccessKey;
    mapping(string contentCreatorId => string) public warChestAccessKey;

    string constant YouTube = "YouTube";

    constructor(address _auctionAddress, address _channelAddress, address _warChestAddress) {
        YouTubeWallet = msg.sender;
        AuctionAddress = _auctionAddress;
        ChannelAddress = _channelAddress;
        WarChestAddress = _warChestAddress;
    }

    struct WatchNowPayLaterRequest {
        string channelId;
        string contentCreatorId;
        string contentId;
        uint256 pricePerViewer;
        uint8 paymentIncrements;
    }

    struct PaymentRequest {
        string channelId;
        string contentCreatorId;
        string contentId;
        uint256 pricePerViewer;
    }

    struct ViewerUpdate {
        string channelId;
        uint256 newAverageWeeklyViewers;
    }

    struct PaymentPlanCredentials {
        string channelId;
        string contentId;
    }

    struct RefundRequest {
        string contentCreatorId;
        string contentId;
        string channelId;
    }

    struct ReturnBidsRequest {
        string contentId;
        string[] userIds;
    }

    struct WalletUpdate {
        string userId;
        address newPersonalWallet;
    }

    function createNewAuction(
        string calldata _contentId,
        uint256 _maxWinners,
        uint256 _minEntryCost,
        address _creatorAddress
    ) external {
        if(!isValidObjectId(_contentId)) revert InvalidBSONObjectId("Invalid contentId: Must be a 24-character hex string");
        bytes memory data = abi.encodeWithSignature("createNewAuction(string,uint256,uint256,address)",
            _contentId,
            _maxWinners,
            _minEntryCost,
            _creatorAddress
        );
        executeTransaction(AuctionAddress, 0, data);
        auctionAccessKey[_contentId] = addressAuthorizationKey[msg.sender];
    }

    function returnBids(
        ReturnBidsRequest[] calldata _requests
    ) external {
        uint256 len = _requests.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(auctionAccessKey[_requests[i].contentId]))) {
                revert("Unauthorized Access: Auction access key mismatch");
            }

            unchecked { ++i; }
        }
        bytes memory data = abi.encodeWithSignature("returnBids((string,string[])[])",
            _requests
        );
        executeTransaction(AuctionAddress, 0, data);
    }

    function setAuctionToNotPurchasable(
        string[] calldata _contentIds
    ) external {
        uint256 len = _contentIds.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(auctionAccessKey[_contentIds[i]]))) {
                revert("Unauthorized Access: Auction access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("setAuctionToNotPurchasable(string[])",
            _contentIds
        );
        executeTransaction(AuctionAddress, 0, data);
    }

    function reactivateAuction(
        string calldata _contentId,
        uint256 _maxWinners,
        uint256 _minEntryCost,
        address _creatorAddress
    ) external hasAuctionAccess(_contentId){
        bytes memory data = abi.encodeWithSignature("reactivateAuction(string,uint256,uint256,address)",
            _contentId,
            _maxWinners,
            _minEntryCost,
            _creatorAddress
        );
        executeTransaction(AuctionAddress, 0, data);
    }

    function sendMana(
        string[] calldata _contentIds
    ) external {
        uint256 len = _contentIds.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(auctionAccessKey[_contentIds[i]]))) {
                revert("Unauthorized Access: Auction access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("sendMana(string[])",
            _contentIds
        );
        executeTransaction(AuctionAddress, 0, data);
    }

    function addChannel(
        string calldata _channelId,
        string calldata _channelName,
        uint256 _averageWeeklyViewers
    ) external {
        if(!isValidObjectId(_channelId)) revert InvalidBSONObjectId("Invalid channelId: Must be a 24-character hex string");
        bytes memory data = abi.encodeWithSignature("addChannel(string,string,uint256)",
            _channelId,
            _channelName,
            _averageWeeklyViewers
        );
        executeTransaction(ChannelAddress, 0, data);
        channelAccessKey[_channelId] = addressAuthorizationKey[msg.sender];
    }

    function payForContent(
        PaymentRequest[] calldata _requests
    ) external {
        uint256 len = _requests.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        bytes32 lastVerifiedChannelHash = bytes32(0);

        for (uint256 i = 0; i < len; ) {
            string calldata channelId = _requests[i].channelId;
            bytes32 currentChannelHash = keccak256(bytes(channelId));

            if (currentChannelHash != lastVerifiedChannelHash) {
                bytes32 channelKeyHash = keccak256(bytes(channelAccessKey[channelId]));
                
                if (senderKeyHash != channelKeyHash) {
                    revert("Unauthorized Access: Channel access key mismatch");
                }
                
                lastVerifiedChannelHash = currentChannelHash;
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("payForContent((string,string,string,uint256)[])",
            _requests
        );
        executeTransaction(ChannelAddress, 0, data);
    }

    function watchNowPayLater(
        WatchNowPayLaterRequest[] calldata _requests
    ) external{
        uint256 len = _requests.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        bytes32 lastVerifiedChannelHash = bytes32(0);

        for (uint256 i = 0; i < len; ) {
            string calldata channelId = _requests[i].channelId;
            bytes32 currentChannelHash = keccak256(bytes(channelId));

            if (currentChannelHash != lastVerifiedChannelHash) {
                bytes32 channelKeyHash = keccak256(bytes(channelAccessKey[channelId]));
                
                if (senderKeyHash != channelKeyHash) {
                    revert("Unauthorized Access: Channel access key mismatch");
                }
                
                lastVerifiedChannelHash = currentChannelHash;
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("watchNowPayLater((string,string,string,uint256,uint8)[])",
            _requests
        );
        executeTransaction(ChannelAddress, 0, data);
    }

    function updateAverageWeeklyViewers(
		ViewerUpdate[] calldata _updates
    ) external{
        uint256 len = _updates.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
  
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(channelAccessKey[_updates[i].channelId]))) {
                revert("Unauthorized Access: Channel access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("updateAverageWeeklyViewers((string,uint256)[])",
            _updates
        );
        executeTransaction(ChannelAddress, 0, data);
    }

    function changeChannelName(
		string calldata _channelId,
        string calldata _newChannelName
    ) external hasChannelAccess(_channelId){
        bytes memory data = abi.encodeWithSignature("changeChannelName(string,string)",
            _channelId,
            _newChannelName
        );
        executeTransaction(ChannelAddress, 0, data);
    }

    function watchNowPayLaterPayments(
        PaymentPlanCredentials[] calldata _keys
    ) external{
        uint256 len = _keys.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        bytes32 lastVerifiedChannelHash = bytes32(0);

        for (uint256 i = 0; i < len; ) {
            string calldata channelId = _keys[i].channelId;
            bytes32 currentChannelHash = keccak256(bytes(channelId));

            if (currentChannelHash != lastVerifiedChannelHash) {
                bytes32 channelKeyHash = keccak256(bytes(channelAccessKey[channelId]));
                
                if (senderKeyHash != channelKeyHash) {
                    revert("Unauthorized Access: Channel access key mismatch");
                }
                
                lastVerifiedChannelHash = currentChannelHash;
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("watchNowPayLaterPayments((string,string)[])",
            _keys
        );
        executeTransaction(ChannelAddress, 0, data);
    }

    function addContentCreator(
		string calldata _userId, 
		address _personalWallet, 
		uint8 _rank
	) external {
        if(!isValidObjectId(_userId)) revert InvalidBSONObjectId("Invalid userId: Must be a 24-character hex string");
        bytes memory data = abi.encodeWithSignature("addContentCreator(string,address,uint8)",
            _userId,
            _personalWallet,
            _rank
        );
        executeTransaction(WarChestAddress, 0, data);
        warChestAccessKey[_userId] = addressAuthorizationKey[msg.sender];
    }

    function sendRefundPayments(
		RefundRequest[] calldata _requests
	) external{
        uint256 len = _requests.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        bytes32 lastVerifiedChannelHash = bytes32(0);

        for (uint256 i = 0; i < len; ) {
            string calldata channelId = _requests[i].channelId;
            bytes32 currentChannelHash = keccak256(bytes(channelId));

            if (currentChannelHash != lastVerifiedChannelHash) {
                bytes32 channelKeyHash = keccak256(bytes(channelAccessKey[channelId]));
                
                if (senderKeyHash != channelKeyHash) {
                    revert("Unauthorized Access: Channel access key mismatch");
                }
                
                lastVerifiedChannelHash = currentChannelHash;
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("sendRefundPayments((string,string,string)[])",
           _requests
        );
        executeTransaction(WarChestAddress, 0, data);
    }

    function sendWatchNowPayLaterRefundPayments(
		RefundRequest[] calldata _requests
	) external {
        uint256 len = _requests.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        bytes32 lastVerifiedChannelHash = bytes32(0);

        for (uint256 i = 0; i < len; ) {
            string calldata channelId = _requests[i].channelId;
            bytes32 currentChannelHash = keccak256(bytes(channelId));

            if (currentChannelHash != lastVerifiedChannelHash) {
                bytes32 channelKeyHash = keccak256(bytes(channelAccessKey[channelId]));
                
                if (senderKeyHash != channelKeyHash) {
                    revert("Unauthorized Access: Channel access key mismatch");
                }
                
                lastVerifiedChannelHash = currentChannelHash;
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("sendWatchNowPayLaterRefundPayments((string,string,string)[])",
            _requests
        );
        executeTransaction(WarChestAddress, 0, data);
    }


    function updatePersonalWallets(
		WalletUpdate[] calldata _updates
	) external {
        uint256 len = _updates.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(warChestAccessKey[_updates[i].userId]))) {
                revert("Unauthorized Access: WarChest access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("updatePersonalWallets((string,address)[])",
            _updates
        );
        executeTransaction(WarChestAddress, 0, data);
    }

    function increaseCreatorRanks(
		string[] calldata _userIds
	) external {
        uint256 len = _userIds.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(warChestAccessKey[_userIds[i]]))) {
                revert("Unauthorized Access: WarChest access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("increaseCreatorRanks(string[])",
            _userIds
        );
        executeTransaction(WarChestAddress, 0, data);
    }

    function sendWeeklyMana(
        string[] calldata _userIds
    ) external {
        uint256 len = _userIds.length;
        if (len == 0) return;

        bytes32 senderKeyHash = keccak256(bytes(addressAuthorizationKey[msg.sender]));
        for (uint256 i = 0; i < len; ) {
            if (senderKeyHash != keccak256(bytes(warChestAccessKey[_userIds[i]]))) {
                revert("Unauthorized Access: WarChest access key mismatch");
            }

            unchecked { ++i; }
        }

        bytes memory data = abi.encodeWithSignature("sendWeeklyMana(string[])",
            _userIds
        );
        executeTransaction(WarChestAddress, 0, data);
    }

    function addAuthorizedAddress(
        address _newAddress
    ) external {
        if(bytes(addressAuthorizationKey[_newAddress]).length != 0) revert("Address already authorized");
        if(msg.sender != YouTubeWallet) revert("Caller must be from YouTube Wallet address");
        addressAuthorizationKey[_newAddress] = YouTube;
    }

    function removeAuthorizedAddress(address _addressAuthorizationKey) external {
        if(msg.sender != YouTubeWallet) revert("Caller must be from YouTube Wallet address");
        if(keccak256(bytes(addressAuthorizationKey[_addressAuthorizationKey])) != keccak256(bytes(YouTube))) revert("Address not authorized");
        delete addressAuthorizationKey[_addressAuthorizationKey];
    }

    modifier isAuthorizedAddress() {
        if(bytes(addressAuthorizationKey[msg.sender]).length == 0) revert("Unauthorized Access: Invalid executor address");
        _;
    }

    modifier hasAuctionAccess(string calldata _contentId) {
        if(keccak256(bytes(addressAuthorizationKey[msg.sender])) != keccak256(bytes(auctionAccessKey[_contentId]))) revert("Unauthorized Access: Auction access key mismatch");
        _;
    }


    modifier hasChannelAccess(string calldata _channelId) {
        if(keccak256(bytes(addressAuthorizationKey[msg.sender])) != keccak256(bytes(channelAccessKey[_channelId]))) revert("Unauthorized Access: Channel access key mismatch");
        _;
    }


    modifier hasWarChestAccess(string calldata _contentCreatorId) {
        if(keccak256(bytes(addressAuthorizationKey[msg.sender])) != keccak256(bytes(warChestAccessKey[_contentCreatorId]))) revert("Unauthorized Access: War Chest access key mismatch");
        _;
    }

    function executeTransaction(
        address to,
        uint256 value,
        bytes memory data
    ) internal isAuthorizedAddress {
        (bool success, bytes memory returnData) = to.call{value: value}(data);
        
        if (!success) {
            if (returnData.length > 0) {
                assembly {
                    let returndata_size := mload(returnData)
                    revert(add(32, returnData), returndata_size)
                }
            } else {
                revert("Transaction Failed: No reason provided");
            }
        }
    }

    /// @notice Validates if a string is a 24-character hex string (BSON ObjectId) - Example Id - 6adf87ad85cc41776bb34121
    function isValidObjectId(string calldata str) public pure returns (bool) {
        bytes memory b = bytes(str);
        // BSON ObjectIds must be exactly 24 characters long
        if (b.length != 24) return false;
        
        // Check if every character is a valid hex character (0-9, a-f, A-F)
        for (uint256 i = 0; i < 24; i++) {
            bytes1 char = b[i];
            if (
                !(char >= 0x30 && char <= 0x39) && // 0-9
                !(char >= 0x61 && char <= 0x66) && // a-f
                !(char >= 0x41 && char <= 0x46)    // A-F
            ) {
                return false;
            }
        }

        return true;
    }

}