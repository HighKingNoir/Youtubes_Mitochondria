import { inject, Service } from '@angular/core';
import { BaseError, encodeFunctionData, parseEther } from 'viem';
import { 
  writeContract, 
  simulateContract, 
  waitForTransactionReceipt, 
  getConnection, 
  reconnect,
} from '@wagmi/core';
import { decentralandManaContract } from '../DecentralandMana/decentralandManaContract';
import { auctionServiceContract } from './auctionServiceContract';
import { config } from '../../Config/config';
import { AlertService } from '../../../Alert/alert-service';
import { environment } from '../../../../../Environment/environment';
import { BatchCall, BatchExecutorService } from '../BatchExecutor/batch-executor-service';

type SupportedChainID = 137 | 31337;
const chainID: SupportedChainID = environment.production ? 137 : 31337;

@Service()
export class AuctionService {
    private batchExecutorService = inject(BatchExecutorService);
    private alertService = inject(AlertService)

    async callPlaceBid(_contentID: string, _userID: string, _mana: string): Promise<boolean | undefined> {
    await this.bidHelper(_contentID, _userID, _mana, 'placeBid');
    return true;
  }

  // async callGaslessPlaceBid(_contentID: string, _userID: string, _mana: string): Promise<any> {
  //   const returnStatus = await this.gaslessBidHelper(_contentID, _userID, _mana, 'PlaceBid')
  //   return returnStatus;
  // }

  async callRaiseBid(_contentID: string, _userID: string, _mana: string): Promise<boolean | undefined> {
    await this.bidHelper(_contentID, _userID, _mana, 'raiseBid');
    return true;
  }

  // async callGaslessRaiseBid(_contentID: string, _userID: string, _mana: string): Promise<any> {
  //   const returnStatus = await this.gaslessBidHelper(_contentID, _userID, _mana, 'RaiseBid')
  //   return returnStatus;
  // }

  async callCancelBid(_contentID: string, _userID: string): Promise<string | undefined> {
    try {
      await this.ensureConnected();
      const request = {
        address: auctionServiceContract.contractAddress as `0x${string}`,
        abi: auctionServiceContract.abi,
        functionName: 'cancelBid',
        args: [_contentID, _userID],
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

  // async callGaslessCancelBid(_contentID: string, _userID: string): Promise<any> {
  //   const cancelBidData = encodeFunctionData({
  //     abi: auctionServiceContract.abi,
  //     functionName: 'cancelBid',
  //     args: [_contentID, _userID],
  //   });

  //   const calls: ContractCall[] = [
  //     { to: auctionServiceContract.contractAddress as `0x${string}`, value: 0n, data: cancelBidData }
  //   ];

  //   return await this.eip7702BatchExecutor.executeSponsoredBatchTransactionEIP5792(calls);
  // }

  private handleError(error: BaseError) {
    this.alertService.addAlert(`Error: ${error.message}`, "error");
  }

  private async bidHelper(_contentID: string, _userID: string, _mana: string, functionName: string): Promise<void> {
    const manaInWei = parseEther(_mana);
    const approveData = encodeFunctionData({
      abi: decentralandManaContract.abi,
      functionName: 'approve',
      args: [auctionServiceContract.contractAddress, manaInWei]
    });

    const bidData = encodeFunctionData({
      abi: auctionServiceContract.abi,
      functionName: functionName,
      args: [_contentID, _userID, manaInWei], 
    });

    const calls: BatchCall[] = [
      { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
      { to: auctionServiceContract.contractAddress as `0x${string}`, value: 0n, data: bidData }
    ];

    await this.batchExecutorService.executeBatchTransaction(calls);
  }

  // private async gaslessBidHelper(
  //   _contentID: string, 
  //   _userID: string, 
  //   _mana: string, 
  //   functionType: FunctionType
  // ): Promise<any> {
  //   const manaInWei = parseEther(_mana);
  //   const approveData = encodeFunctionData({
  //     abi: decentralandManaContract.abi,
  //     functionName: 'approve',
  //     args: [auctionServiceContract.contractAddress, manaInWei]
  //   });

  //   let bidData = encodeFunctionData({
  //     abi: auctionServiceContract.abi,
  //     functionName: 'placeBid',
  //     args: [_contentID, _userID, manaInWei], 
  //   });

  //   if(functionType == 'RaiseBid') {
  //     bidData = encodeFunctionData({
  //       abi: auctionServiceContract.abi,
  //       functionName: 'raiseBid',
  //       args: [_contentID, _userID, manaInWei], 
  //     });
  //   }

  //   const calls: ContractCall[] = [
  //     { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
  //     { to: auctionServiceContract.contractAddress as `0x${string}`, value: 0n, data: bidData }
  //   ];

  //   return await this.eip7702BatchExecutor.executeSponsoredBatchTransactionEIP5792(calls);
  // }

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
