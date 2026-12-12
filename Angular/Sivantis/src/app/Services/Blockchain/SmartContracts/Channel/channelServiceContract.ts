import { environment } from "../../../../../Environment/environment";


export const channelServiceContract = {
    contractAddress: environment.Contract_Channel_Address,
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
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelName",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "averageWeeklyViewers",
				"type": "uint256"
			}
		],
		"name": "ChannelAdded",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "address",
				"name": "funder",
				"type": "address"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "ChannelFunded",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "newChannelName",
				"type": "string"
			}
		],
		"name": "ChannelNameChanged",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentCreatorId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "totalPrice",
				"type": "uint256"
			}
		],
		"name": "PayForContent",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "_refundAmount",
				"type": "uint256"
			}
		],
		"name": "RefundPayment",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "averageWeeklyViewers",
				"type": "uint256"
			}
		],
		"name": "UpdatedAverageWeeklyViewers",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentCreatorId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			},
			{
				"indexed": true,
				"internalType": "uint256",
				"name": "totalPrice",
				"type": "uint256"
			},
			{
				"indexed": true,
				"internalType": "uint8",
				"name": "paymentIncrements",
				"type": "uint8"
			}
		],
		"name": "WatchNowPayLater",
		"type": "event"
	},
	{
		"anonymous": false,
		"inputs": [
			{
				"indexed": false,
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"indexed": false,
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			}
		],
		"name": "WatchNowPayLaterPayment",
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
		"name": "activePaymentPlans",
		"outputs": [
			{
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			}
		],
		"stateMutability": "view",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "bytes32",
				"name": "paymentlanHash",
				"type": "bytes32"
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
				"internalType": "string",
				"name": "_channelId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "_channelName",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_averageWeeklyViewers",
				"type": "uint256"
			}
		],
		"name": "addChannel",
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
		"inputs": [
			{
				"internalType": "string",
				"name": "_channelId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "_newChannelName",
				"type": "string"
			}
		],
		"name": "changeChannelName",
		"outputs": [],
		"stateMutability": "nonpayable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"internalType": "string",
				"name": "channelId",
				"type": "string"
			}
		],
		"name": "findChannelById",
		"outputs": [
			{
				"internalType": "int256",
				"name": "balance",
				"type": "int256"
			},
			{
				"internalType": "uint256",
				"name": "averageWeeklyViewers",
				"type": "uint256"
			},
			{
				"internalType": "string",
				"name": "channelName",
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
				"name": "channelId",
				"type": "string"
			},
			{
				"internalType": "string",
				"name": "contentId",
				"type": "string"
			}
		],
		"name": "findPaymentPlans",
		"outputs": [
			{
				"internalType": "uint256",
				"name": "paymentInWei",
				"type": "uint256"
			},
			{
				"internalType": "uint8",
				"name": "increments",
				"type": "uint8"
			},
			{
				"internalType": "uint256",
				"name": "lastActionTime",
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
				"name": "_channelId",
				"type": "string"
			},
			{
				"internalType": "uint256",
				"name": "_manaAmountInWei",
				"type": "uint256"
			}
		],
		"name": "fundChannel",
		"outputs": [],
		"stateMutability": "nonpayable",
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
				"internalType": "string",
				"name": "_channelId",
				"type": "string"
			}
		],
		"name": "getChannelBalance",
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
				"internalType": "string",
				"name": "channelName",
				"type": "string"
			}
		],
		"name": "getChannelIdFromChannelName",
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
				"name": "offset",
				"type": "uint256"
			},
			{
				"internalType": "uint256",
				"name": "limit",
				"type": "uint256"
			}
		],
		"name": "getChannelsPaginated",
		"outputs": [
			{
				"components": [
					{
						"internalType": "int256",
						"name": "balance",
						"type": "int256"
					},
					{
						"internalType": "uint256",
						"name": "averageWeeklyViewers",
						"type": "uint256"
					},
					{
						"internalType": "string",
						"name": "channelName",
						"type": "string"
					}
				],
				"internalType": "struct ChannelService.Channel[]",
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
				"internalType": "uint256",
				"name": "",
				"type": "uint256"
			}
		],
		"name": "listOfChannelsIds",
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
				"components": [
					{
						"internalType": "string",
						"name": "channelId",
						"type": "string"
					},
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
						"internalType": "uint256",
						"name": "pricePerViewer",
						"type": "uint256"
					}
				],
				"internalType": "struct ChannelService.PaymentRequest[]",
				"name": "_requests",
				"type": "tuple[]"
			}
		],
		"name": "payForContent",
		"outputs": [],
		"stateMutability": "payable",
		"type": "function"
	},
	{
		"inputs": [
			{
				"components": [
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
				"internalType": "struct ChannelService.ChannelRefund[]",
				"name": "_refunds",
				"type": "tuple[]"
			}
		],
		"name": "receiveRefundPayments",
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
						"name": "channelId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					},
					{
						"internalType": "uint256",
						"name": "amount",
						"type": "uint256"
					}
				],
				"internalType": "struct ChannelService.WatchNowPayLaterRefund[]",
				"name": "_refunds",
				"type": "tuple[]"
			}
		],
		"name": "receiveWatchNowPayLaterRefundPayments",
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
				"internalType": "address payable",
				"name": "_warChestServiceAddress",
				"type": "address"
			}
		],
		"name": "setWarChestServiceAddress",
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
						"name": "channelId",
						"type": "string"
					},
					{
						"internalType": "uint256",
						"name": "newAverageWeeklyViewers",
						"type": "uint256"
					}
				],
				"internalType": "struct ChannelService.ViewerUpdate[]",
				"name": "_updates",
				"type": "tuple[]"
			}
		],
		"name": "updateAverageWeeklyViewers",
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
						"name": "channelId",
						"type": "string"
					},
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
						"internalType": "uint256",
						"name": "pricePerViewer",
						"type": "uint256"
					},
					{
						"internalType": "uint8",
						"name": "paymentIncrements",
						"type": "uint8"
					}
				],
				"internalType": "struct ChannelService.WatchNowPayLaterRequest[]",
				"name": "_requests",
				"type": "tuple[]"
			}
		],
		"name": "watchNowPayLater",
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
						"name": "channelId",
						"type": "string"
					},
					{
						"internalType": "string",
						"name": "contentId",
						"type": "string"
					}
				],
				"internalType": "struct ChannelService.PaymentPlanCredentials[]",
				"name": "_keys",
				"type": "tuple[]"
			}
		],
		"name": "watchNowPayLaterPayments",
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