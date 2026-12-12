import { environment } from "../../../../../Environment/environment";

export const auctionServiceContract = {
    contractAddress: environment.Contract_Auction_Address,
    abi:[
	{
		"inputs": [
			{
				"internalType": "address",
				"name": "tokenAddress",
				"type": "address"
			}
		],
		"stateMutability": "nonpayable",
		"type": "constructor"
	},
	{
		"inputs": [],
		"name": "ReentrancyGuardReentrantCall",
		"type": "error"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "creatorId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "maxWinners",
				"type": "uint256"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "minEntryCost",
				"type": "uint256"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "creatorAddress",
				"type": "address"
			}
		],
		"name": "AuctionReactivated",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "userAddress",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "BidCancelled",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "userAddress",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "BidPlaced",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "userAddress",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "BidRaised",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "userAddress",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "BidReturned",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "ManaSentToCreator",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "creatorId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "maxWinners",
				"type": "uint256"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "minEntryCost",
				"type": "uint256"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "creatorAddress",
				"type": "address"
			}
		],
		"name": "NewAuction",
		"type": "event"
	},
	{
		"stateMutability": "payable",
		"type": "fallback"
	},
	{
		"inputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"name": "activeAuctions",
		"outputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			}
		],
		"name": "activeRegistry",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "address",
				"name": "_newContractAddress",
				"type": "address"
			}
		],
		"name": "addOverseer",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "address",
				"name": "",
				"type": "address"
			}
		],
		"name": "allowedAddresses",
		"outputs": [
			{
				"internalType": "bool",
				"name": "",
				"type": "bool"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"name": "auctionBidders",
		"outputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			}
		],
		"name": "auctionEpoch",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			},
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			}
		],
		"name": "bidderIndex",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			}
		],
		"name": "cancelBid",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_maxWinners",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "_minEntryCost",
				"type": "uint256"
			},
			{
				"internalType": "address",
				"name": "_creatorAddress",
				"type": "address"
			}
		],
		"name": "createNewAuction",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			}
		],
		"name": "findAuctionByContentId",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "maxWinners",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "minEntryCost",
				"type": "uint256"
			},
			{
				"internalType": "bool",
				"name": "isPurchasable",
				"type": "bool"
			},
			{
				"internalType": "address",
				"name": "creatorAddress",
				"type": "address"
			},
			{
				"internalType": "uint256",
				"name": "totalBalance",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			},
			{
				"internalType": "string",
				"name": "",
				"type": "string"
			}
		],
		"name": "findBidByContentIdAndUserId",
		"outputs": [
			{
				"internalType": "address",
				"name": "bidAddress",
				"type": "address"
			},
			{
				"internalType": "string",
				"name": "userId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "amount",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "uint256",
				"name": "offset",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "limit",
				"type": "uint256"
			}
		],
		"name": "getActiveAuctionsPaginated",
		"outputs": [
			{
				"components": [
					{
						"internalType": "uint256",
						"name": "maxWinners",
						"type": "uint256"
					},
					{
						"internalType": "uint256",
						"name": "minEntryCost",
						"type": "uint256"
					},
					{
						"internalType": "bool",
						"name": "isPurchasable",
						"type": "bool"
					},
					{
						"internalType": "address",
						"name": "creatorAddress",
						"type": "address"
					},
					{
						"internalType": "uint256",
						"name": "totalBalance",
						"type": "uint256"
					}
				],
				"internalType": "struct AuctionService.Auction[]",
				"name": "page",
				"type": "tuple[]"
			},
			{
				"internalType": "uint256",
				"name": "total",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "offset",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "limit",
				"type": "uint256"
			}
		],
		"name": "getAuctionBidsPaginated",
		"outputs": [
			{
				"components": [
					{
						"internalType": "address",
						"name": "bidAddress",
						"type": "address"
					},
					{
						"internalType": "string",
						"name": "userId",
						"type": "string"
					},
					{
						"internalType": "uint256",
						"name": "amount",
						"type": "uint256"
					}
				],
				"internalType": "struct AuctionService.Bid[]",
				"name": "page",
				"type": "tuple[]"
			},
			{
				"internalType": "uint256",
				"name": "total",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [],
		"name": "getBalance",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "uint256",
				"name": "manaAmount",
				"type": "uint256"
			}
		],
		"name": "getManaAmountInUSD",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [],
		"name": "getManaPrice",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "placeBid",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "raiseBid",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_maxWinners",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "_minEntryCost",
				"type": "uint256"
			},
			{
				"internalType": "address",
				"name": "_creatorAddress",
				"type": "address"
			}
		],
		"name": "reactivateAuction",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "address",
				"name": "_overseerAddress",
				"type": "address"
			}
		],
		"name": "removeOverseer",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"components": [
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					},
					{
						"internalType": "string[]",
						"name": "userIds",
						"type": "string[]"
					}
				],
				"internalType": "struct AuctionService.ReturnBidsRequest[]",
				"name": "_requests",
				"type": "tuple[]"
			}
		],
		"name": "returnBids",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string[]",
				"name": "_contentIds",
				"type": "string[]"
			}
		],
		"name": "sendMana",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string[]",
				"name": "_contentIds",
				"type": "string[]"
			}
		],
		"name": "setAuctionToNotPurchasable",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"stateMutability": "payable",
		"type": "receive"
	}
]
}