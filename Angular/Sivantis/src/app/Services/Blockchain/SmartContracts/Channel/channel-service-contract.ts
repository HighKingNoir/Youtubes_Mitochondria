import { inject, Service } from '@angular/core';
import { encodeFunctionData, formatEther } from 'viem';
import { decentralandManaContract } from '../DecentralandMana/decentralandManaContract';
import { channelServiceContract } from './channelServiceContract';
import { config } from '../../Config/config';
import { readContract } from '@wagmi/core';
import { BatchCall, BatchExecutorService } from '../BatchExecutor/batch-executor-service';

@Service()
export class ChannelServiceContract {
    private batchExecutorService = inject(BatchExecutorService);

    
  async callfundChannel(channelId: string, amountInWei: bigint): Promise<boolean> {
    const approveData = encodeFunctionData({
      abi: decentralandManaContract.abi,
      functionName: 'approve',
      args: [channelServiceContract.contractAddress, amountInWei]
    });

    const fundData = encodeFunctionData({
      abi: channelServiceContract.abi,
      functionName: 'fundChannel',
      args: [channelId, amountInWei]
    });

    const calls: BatchCall[] = [
      { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
      { to: channelServiceContract.contractAddress as `0x${string}`, value: 0n, data: fundData }
    ];

    await this.batchExecutorService.executeBatchTransaction(calls);
    return true;
  }

  // async callGaslessFundChannel(channelId: string, amountInWei: bigint): Promise<any> {
  //     const approveData = encodeFunctionData({
  //       abi: decentralandManaContract.abi,
  //       functionName: 'approve',
  //       args: [channelServiceContract.contractAddress, amountInWei]
  //     });

  //     const fundData = encodeFunctionData({
  //       abi: channelServiceContract.abi,
  //       functionName: 'fundChannel',
  //       args: [channelId, amountInWei]
  //     });

  //     const calls: ContractCall[] = [
  //       { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
  //       { to: channelServiceContract.contractAddress as `0x${string}`, value: 0n, data: fundData }
  //     ];
  
  //     return await this.eip7702BatchExecutor.executeSponsoredBatchTransactionEIP5792(calls);
  //   }


  async callGetChannelBalance(_channelId: string): Promise<number> {
  try {
    const data = await readContract(config, {
      address: channelServiceContract.contractAddress as `0x${string}`,
      abi: channelServiceContract.abi,
      functionName: 'getChannelBalance',
      args: [_channelId],
    });

    return Number(formatEther(data as bigint));
  } catch (error) {
    console.error('Failed to read channel balance:', error);
    return 0;
  }
}
}
