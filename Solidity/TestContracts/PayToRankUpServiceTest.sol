// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

import {IERC20} from "@openzeppelin/contracts/token/ERC20/IERC20.sol";
import {AggregatorV3Interface} from "@chainlink/contracts/src/v0.8/interfaces/AggregatorV3Interface.sol";
import "@openzeppelin/contracts/utils/ReentrancyGuard.sol";

contract PayToRankUpService is ReentrancyGuard{
    IERC20 immutable POLYGON_MANA;
    address immutable NoirelicWallet;
    AggregatorV3Interface immutable priceFeed = AggregatorV3Interface(0xA1CbF3Fe43BC3501e3Fc4b573e822c70e76A7512);

    mapping(string userID => bool) public hasPaidArchonPassList;
    mapping(string userID => bool) public hasPaidMasterPassList;

    uint256 testManaPrice = 7398098;

    event ArchonPassPurchased(string userId);
    event MasterPassPurchased(string userId);

    constructor(address tokenAddress) {
        POLYGON_MANA = IERC20(tokenAddress); 
        NoirelicWallet = msg.sender;
    }

    function ArchonPass(
        string calldata _userID
    ) external nonReentrant{
        if(hasPaidArchonPassList[_userID]) revert("Already Paid");
        uint256 manaPrice = getManaPrice(); 
        uint256 usdScaled = 250000 * 1e8;
        uint256 manaAmountWei = (usdScaled * 1e18) / manaPrice;
        
        if(!POLYGON_MANA.transferFrom(msg.sender, NoirelicWallet, manaAmountWei)) revert("Failed to send mana");
        
        hasPaidArchonPassList[_userID] = true;
        emit ArchonPassPurchased(_userID);
    }

    function MasterPass(
        string calldata _userID
    ) external nonReentrant{
        if(hasPaidMasterPassList[_userID]) revert("Already Paid");
        uint256 manaPrice = getManaPrice(); 
        uint256 usdScaled = 75000 * 1e8;
        uint256 manaAmountWei = (usdScaled * 1e18) / manaPrice;
        
        if(!POLYGON_MANA.transferFrom(msg.sender, NoirelicWallet, manaAmountWei)) revert("Failed to send mana");
        
        hasPaidMasterPassList[_userID] = true;
        emit MasterPassPurchased(_userID);
    }

    function getManaPrice() internal view returns (uint256) {
        return testManaPrice;
        // (, int256 answer, , , ) = priceFeed.latestRoundData();
        // if(answer <= 0) revert("Oracle Malfunction");
        // return uint256(answer);
    }

}