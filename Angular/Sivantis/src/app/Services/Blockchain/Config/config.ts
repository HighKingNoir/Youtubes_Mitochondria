
import { polygon } from '@wagmi/core/chains'
import { anvil } from './anvil'
import { environment } from '../../../../Environment/environment'
import { WagmiAdapter } from '@reown/appkit-adapter-wagmi'

const network = environment.production ? polygon : anvil
const projectId = environment.Wallet_Connect_Project_Id

export const wagmiAdapter = new WagmiAdapter({
  networks: [network],
  // ssr: true,
  projectId
})


export const config = wagmiAdapter.wagmiConfig

