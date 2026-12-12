import { defineChain } from "viem";

export const anvil = defineChain({
  id: 31337, // Anvil default chain ID
  name: 'Anvil',
  nativeCurrency: { name: 'Ether', symbol: 'ETH', decimals: 18 },
  rpcUrls: {
    default: { http: ['http://127.0.0.1:8545'] }, // Default Anvil RPC URL
  },
  blockExplorers: {
    default: { name: 'Anvil Explorer', url: 'http://127.0.0.1:8545' }, // You can customize this URL if you have a local block explorer
  },
  contracts: {
    
  },
})
