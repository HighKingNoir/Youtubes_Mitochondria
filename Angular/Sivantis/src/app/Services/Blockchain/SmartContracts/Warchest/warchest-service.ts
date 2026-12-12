import { inject, Service } from '@angular/core';
import { config } from '../../Config/config';
import { formatEther, parseEther, encodeFunctionData, BaseError } from 'viem';
import { getConnection, readContract, reconnect, simulateContract, waitForTransactionReceipt, writeContract} from '@wagmi/core';
import { warchestServiceContract } from './warchestServiceContract';
import { AlertService } from '../../../Alert/alert-service';
import { environment } from '../../../../../Environment/environment';


type SupportedChainID = 137 | 31337;
const chainID: SupportedChainID = environment.production ? 137 : 31337;

@Service()
export class WarchestService {
  private alertService =inject(AlertService);

  async callGetUserBalance(_userID: string): Promise<number | undefined> {
    return new Promise<number | undefined>((resolve, ) => {
      readContract(config,{
        address: warchestServiceContract.contractAddress as `0x${string}`,
        abi: warchestServiceContract.abi,
        functionName: 'getCreatorsBalance',
        args: [_userID],
      }).then(data => {
        resolve(Number(formatEther(data as bigint)))
      })
    })
  }



  async callUserWithdraw(_userID: string, manaAmount: number): Promise<string> {
    try {
      await this.ensureConnected();
      const manaInWei = parseEther(manaAmount.toFixed(18));
      const request = {
        address: warchestServiceContract.contractAddress as `0x${string}`,
        abi: warchestServiceContract.abi,
        functionName: 'userWithdraw',
        args: [_userID, manaInWei],
        chainId: chainID
      };

      await simulateContract(config, request);
      const txHash = await writeContract(config, request);
      const receipt = await waitForTransactionReceipt(config, { hash: txHash });
      return receipt.transactionHash;

    } catch (error) {
      if (error instanceof BaseError) {
        this.handleError(error);
      }
      throw error;
    }

  }
  
  private handleError(error: BaseError) {
    this.alertService.addAlert(`Error: ${error.message}`, "error");
  }

  private async ensureConnected(): Promise<`0x${string}`> {
    const account = getConnection(config);
    if (account.status !== "connected") {
      await reconnect(config);
    }
    const currentAddress = getConnection(config).address;
    if (!currentAddress) throw new Error("Wallet not connected");
    return currentAddress;
  }  
}
