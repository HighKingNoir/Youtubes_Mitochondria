import { inject, Service } from '@angular/core';
import { AppKit, createAppKit } from '@reown/appkit';
import { formatUnits, formatEther } from 'viem';
import { getBalance, readContract } from '@wagmi/core'
import { polygon } from 'viem/chains';
import { environment } from '../../../../Environment/environment';
import { wagmiAdapter, config } from '../Config/config';
import { anvil } from '../Config/anvil';
import { AlertService } from '../../Alert/alert-service';

@Service()
export class ConnectWalletService {
    private alertService = inject(AlertService);

    private web3Modal: AppKit
    Logo = "assets/Logo.png"

    //Constructs web3 modal for the connection of a wallet
    constructor() {
        const projectId = environment.Wallet_Connect_Project_Id
        const metadata = {
            name: 'Sivantis',
            description: 'AppKit Example',
            url: environment.FrontEndURL.replace(/\/$/, ''), // origin must match your domain & subdomain.
            icons: [this.Logo]
        }
        const network = environment.production ? polygon : anvil

        this.web3Modal = createAppKit({
            adapters: [wagmiAdapter],
            networks: [network],
            metadata: metadata,
            projectId,
            features: {
                analytics: true,
                email: false,
                socials: ['google', 'x', 'github', 'discord'],
            }
        })

    }

    isConnected(): boolean {
        return this.web3Modal.getAccount()?.status == "connected"
    }

    getConnectedAccount(): string | undefined {
        return this.web3Modal.getAccount()?.address
    }

    //Opens the web3Modal, connects Sivantis with user's personal wallet, and returns their wallet address.
    async connectAccount(): Promise<void> {
        if(!!environment.Wallet_Connect_Project_Id === false) {
            this.alertService.addAlert("Set Wallet_Connect_Project_Id in environment.ts file", "danger");
            return;
        }
        return new Promise<void>(async (resolve, reject) => {
            try {
                this.web3Modal.open()
                this.web3Modal.subscribeState(state => {
                    if (!state.open) {
                        resolve()
                    }
                })
            } catch (error) {
                reject(error); // Reject the promise if there's an error
            }
        });
    }

    async disconnectAccount(): Promise<void> {
        return new Promise<void>((resolve,) => {
            this.web3Modal.disconnect("eip155").then(result => {
                localStorage.removeItem("@appkit/ens_cache")
                localStorage.removeItem("@appkit/native_balance_cache")
                resolve()
            })
        })

    }

    //Views and returns the balance of the user's connect wallet
    async accountManaBalance(account: string): Promise<number> {
        const balance = await readContract(config, {
            address: environment.Contract_Decentraland_Mana_Address as `0x${string}`,
            abi: [
                {
                    name: 'balanceOf',
                    type: 'function',
                    stateMutability: 'view',
                    inputs: [
                        {
                            name: 'owner',
                            type: 'address'
                        }
                    ],
                    outputs: [
                        {
                            name: '',
                            type: 'uint256'
                        }
                    ]
                }
            ],
            functionName: 'balanceOf',
            args: [account as `0x${string}`]
        });

        return Number(formatUnits(balance, 18));
    }

    //Views and returns the balance of the user's connect wallet
    async accountMaticbalance(account: string): Promise<number> {
        return new Promise<number>((resolve,) => {
            getBalance(config, {
                address: account as `0x${string}`,
            }).then(balance => {
                if (balance) {
                    resolve(Number(formatEther(balance.value)));
                }
            })
        })
    }
}
