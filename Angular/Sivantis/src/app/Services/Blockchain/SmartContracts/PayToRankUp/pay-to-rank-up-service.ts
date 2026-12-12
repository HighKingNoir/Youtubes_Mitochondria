import { inject, Service } from '@angular/core';
import { parseEther, encodeFunctionData } from 'viem';
import { decentralandManaContract } from '../DecentralandMana/decentralandManaContract';
import { payToRankUpContract } from './payToRankUpContract';
import { BatchCall, BatchExecutorService } from '../BatchExecutor/batch-executor-service';

@Service()
export class PayToRankUpService {
    private batchExecutorService = inject(BatchExecutorService);

     async callArchonPass(_userID: string, MANA_PRICE: number): Promise<boolean> {
      const manaInEther = 260000 / MANA_PRICE;
      const manaInWei = parseEther(manaInEther.toFixed(18)); 

      const approveData = encodeFunctionData({
        abi: decentralandManaContract.abi,
        functionName: 'approve',
        args: [payToRankUpContract.contractAddress, manaInWei]
      });

      const archonPassData = encodeFunctionData({
        abi: payToRankUpContract.abi,
        functionName: 'ArchonPass',
        args: [_userID],
      });

      const calls: BatchCall[] = [
        { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
        { to: payToRankUpContract.contractAddress as `0x${string}`, value: 0n, data: archonPassData }
      ];

      await this.batchExecutorService.executeBatchTransaction(calls);
      return true
    }

  async callMasterPass(_userID: string, MANA_PRICE: number): Promise<boolean> {
    const manaInEther = 76000 / MANA_PRICE;
    const manaInWei = parseEther(manaInEther.toFixed(18)); 

    const approveData = encodeFunctionData({
      abi: decentralandManaContract.abi,
      functionName: 'approve',
      args: [payToRankUpContract.contractAddress, manaInWei]
    });

    const masterPassData = encodeFunctionData({
      abi: payToRankUpContract.abi,
      functionName: 'MasterPass',
      args: [_userID],
    });

    const calls: BatchCall[] = [
      { to: decentralandManaContract.contractAddress as `0x${string}`, value: 0n, data: approveData },
      { to: payToRankUpContract.contractAddress as `0x${string}`, value: 0n, data: masterPassData }
    ];

    await this.batchExecutorService.executeBatchTransaction(calls);
    return true;
  }
}
