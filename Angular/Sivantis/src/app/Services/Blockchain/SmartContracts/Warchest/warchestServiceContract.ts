import { environment } from "../../../../../Environment/environment";



export const warchestServiceContract = {
    contractAddress: environment.Contract_Warchest_Address,
    abi:[
	{
		"inputs": [
			{
				"internalType": "address payable",
				"name": "_channelServiceAddress",
				"type": "address"
			},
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
				"name": "_userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "personalWallet",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint8",
				"name": "rank",
				"type": "uint8"
			}
		],
		"name": "ContentCreatorAdded",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint8",
				"name": "rank",
				"type": "uint8"
			}
		],
		"name": "CreatorRankIncreased",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "wallet",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "amountWithdrew",
				"type": "uint256"
			}
		],
		"name": "ManaWithdrawal",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentCreatorId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "_channelId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "_amount",
				"type": "uint256"
			}
		],
		"name": "PaymentReceived",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentCreatorId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "_contentId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "_channelId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "_amount",
				"type": "uint256"
			}
		],
		"name": "PaymentReturned",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "newPersonalWallet",
				"type": "address"
			}
		],
		"name": "PersonalWalletUpdated",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "wallet",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "amountSent",
				"type": "uint256"
			}
		],
		"name": "WeeklyManaSent",
		"type": "event"
	},
	{
		"stateMutability": "payable",
		"type": "fallback"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "_userId",
				"type": "string"
			},
			{
				"internalType": "address",
				"name": "_personalWallet",
				"type": "address"
			},
			{
				"internalType": "uint8",
				"name": "_rank",
				"type": "uint8"
			}
		],
		"name": "addContentCreator",
		"outputs": [],
		"stateMutability": "nonpayable",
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
		"inputs": [],
		"name": "basePay",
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
				"name": "contentId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			}
		],
		"name": "findBalance",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "balance",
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
				"name": "userId",
				"type": "string"
			}
		],
		"name": "findContentCreatorById",
		"outputs": [
			{
				"internalType": "address",
				"name": "personalWallet",
				"type": "address"
			},
			{
				"internalType": "int256",
				"name": "balance",
				"type": "int256"
			},
			{
				"internalType": "uint8",
				"name": "rank",
				"type": "uint8"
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
				"name": "offset",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "limit",
				"type": "uint256"
			}
		],
		"name": "getContentCreatorsPaginated",
		"outputs": [
			{
				"components": [
					{
						"internalType": "address",
						"name": "personalWallet",
						"type": "address"
					},
					{
						"internalType": "int256",
						"name": "balance",
						"type": "int256"
					},
					{
						"internalType": "uint8",
						"name": "rank",
						"type": "uint8"
					}
				],
				"internalType": "struct WarChestService.ContentCreator[]",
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
				"name": "_userId",
				"type": "string"
			}
		],
		"name": "getCreatorsBalance",
		"outputs": [
			{
				"internalType": "int256",
				"name": "",
				"type": "int256"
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
		"inputs": [
			{
				"internalType": "int256",
				"name": "manaBalance",
				"type": "int256"
			}
		],
		"name": "getManaBalanceInUSD",
		"outputs": [
			{
				"internalType": "int256",
				"name": "",
				"type": "int256"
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
				"internalType": "string[]",
				"name": "_userIds",
				"type": "string[]"
			}
		],
		"name": "increaseCreatorRanks",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"name": "listOfContentCreatorsIds",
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
				"internalType": "uint256",
				"name": "_newBasePay",
				"type": "uint256"
			}
		],
		"name": "raiseBasePay",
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
						"name": "contentCreatorId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "channelId",
						"type": "string"
					},
					{
						"internalType": "uint256",
						"name": "amount",
						"type": "uint256"
					}
				],
				"internalType": "struct WarChestService.WarChestPayment[]",
				"name": "_payments",
				"type": "tuple[]"
			}
		],
		"name": "receivePayments",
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
						"name": "contentCreatorId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "channelId",
						"type": "string"
					}
				],
				"internalType": "struct WarChestService.RefundRequest[]",
				"name": "_requests",
				"type": "tuple[]"
			}
		],
		"name": "sendRefundPayments",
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
						"name": "contentCreatorId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "channelId",
						"type": "string"
					}
				],
				"internalType": "struct WarChestService.RefundRequest[]",
				"name": "_requests",
				"type": "tuple[]"
			}
		],
		"name": "sendWatchNowPayLaterRefundPayments",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string[]",
				"name": "_userIds",
				"type": "string[]"
			}
		],
		"name": "sendWeeklyMana",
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
						"name": "userId",
						"type": "string"
					},
					{
						"internalType": "address",
						"name": "newPersonalWallet",
						"type": "address"
					}
				],
				"internalType": "struct WarChestService.WalletUpdate[]",
				"name": "_updates",
				"type": "tuple[]"
			}
		],
		"name": "updatePersonalWallets",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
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
		"name": "userWithdraw",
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