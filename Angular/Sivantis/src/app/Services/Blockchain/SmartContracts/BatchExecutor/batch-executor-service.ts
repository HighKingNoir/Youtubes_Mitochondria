import { computed, inject, Injectable, Service, signal } from '@angular/core';
import { Address, createPublicClient, createWalletClient, custom, Hex, http, UserRejectedRequestError } from 'viem';
import { polygon } from 'viem/chains';
import { anvil } from '../../Config/anvil';
import { privateKeyToAccount } from 'viem/accounts';
import { getConnection, reconnect } from '@wagmi/core';
import { config } from '../../Config/config';
import { environment } from '../../../../../Environment/environment';
import { eip7702Contract } from './eip7702-batch-executor-contract';
import { AlertService } from '../../../Alert/alert-service';

export interface BatchCall {
  to: Address;
  data: Hex;
  value?: bigint;
}

export const LOCAL_PRIVATE_KEYS: Record<string, string> = {
  '0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266': '0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80',
  '0x70997970C51812dc3A010C7d01b50e0d17dc79C8': '0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d',
  '0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC': '0x5de4111afa1a4b94908f83103eb1f1706367c2e68ca870fc3fb9a804cdab365a',
  '0x90F79bf6EB2c4f870365E785982E1f101E93b906': '0x7c852118294e51e653712a81e05800f419141751be58f605c371e15141b007a6',
  '0x15d34AAf54267DB7D7c367839AAf71A00a2C6A65': '0x47e179ec197488593b187f80a00eb0da91f1b9d0b13f8733639f19c30a34926a',
  '0x9965507D1a55bcC2695C58ba16FB37d819B0A4dc': '0x8b3a350cf5c34c9194ca85829a2df0ec3153be0318b5e2d3348e872092edffba',
  '0x976EA74026E726554dB657fA54763abd0C3a0aa9': '0x92db14e403b83dfe3df233f83dfa3a0d7096f21ca9b0d6d6b8d88b2b4ec1564e',
  '0x14dC79964da2C08b23698B3D3cc7Ca32193d9955': '0x4bbbf85ce3377467afe5d46f804f221813b2bb87f24d81f60f1fcdbf7cbf4356',
  '0x23618e81E3f5cdF7f54C3d65f7FBc0aBf5B21E8f': '0xdbda1821b80551c9d65939329250298aa3472ba22feea921c0cf5d620ea67b97',
  '0xa0Ee7A142d267C1f36714E4a8F75612F20a79720': '0x2a871d0798f97d79848a013d4936a73bf4cc922c825d33c1cf7073dff6d409c6'
} as const;

/** Abstract token: the app injects this, never a concrete executor. */
export abstract class BatchExecutor {
  abstract execute(calls: readonly BatchCall[]): Promise<void>;
}

@Injectable()
export class AnvilBatchExecutor extends BatchExecutor {

  async execute(calls: readonly BatchCall[]) {
    const userAddress = await this.ensureConnected();
    const account = privateKeyToAccount(LOCAL_PRIVATE_KEYS[userAddress] as Hex);
    const pub = createPublicClient({
      chain: anvil,
      transport: http('http://127.0.0.1:8545'),
    });
    const wallet = createWalletClient({
      account: account,
      chain: anvil,
      transport: http('http://127.0.0.1:8545'),
    });

    const impl = environment.Contract_EIP7702BatchExecutor_Address as Address;
 
    // Delegation persists on-chain, so only sign it the first time.
    const code = await pub.getCode({ address: account.address });
    const delegated = code?.toLowerCase() === `0xef0100${impl.slice(2)}`.toLowerCase();
    const authorizationList = delegated
      ? undefined
      : [await wallet.signAuthorization({ contractAddress: impl, account: account, executor: 'self' })];

 
    const hash = await wallet.writeContract({
      address: account.address, // call yourself
      abi: eip7702Contract.abi,
      functionName: 'execute',
      args: [calls.map((c) => ({ to: c.to, value: c.value ?? 0n, data: c.data }))],
      authorizationList,
    });
 
    const receipt = await pub.waitForTransactionReceipt({ hash });
    if (receipt.status !== 'success') throw new Error('Batch reverted');
  }

  private async ensureConnected(): Promise<`0x${string}`> {
    const account = getConnection(config);
    if (account.status !== 'connected') {
      await reconnect(config);
    }
    const currentAddress = getConnection(config).address;
    if (!currentAddress) throw new Error('Wallet not connected');
    return currentAddress;
  }
}


@Injectable()
export class WalletBatchExecutor extends BatchExecutor {
  async execute(calls: readonly BatchCall[]) {
    const provider = (window as any).ethereum;
    if (!provider) throw new Error('No wallet found');
 
    const wallet = createWalletClient({ chain: polygon, transport: custom(provider) });
    const pub = createPublicClient({ chain: polygon, transport: custom(provider) });
    const [account] = await wallet.requestAddresses();
    await wallet.switchChain({ id: polygon.id });

    const caps = await wallet.getCapabilities({ account, chainId: polygon.id });
    const atomic = caps?.atomic?.status; // exact shape varies by viem version

    if (atomic !== 'supported' && atomic !== 'ready') {
      for (const c of calls) {
          const hash = await wallet.sendTransaction({ account, to: c.to, data: c.data });
          await pub.waitForTransactionReceipt({ hash }); // wait before the next call
      }
    }
 
    const { id } = await wallet.sendCalls({
      account,
      calls: [...calls],
    });
    const result = await wallet.waitForCallsStatus({ id });
    if (result.status !== 'success') throw new Error('Batch failed');
  }
}

export type BatchStatus = 'idle' | 'pending' | 'success' | 'error';

@Service()
export class BatchExecutorService {
  private readonly executor = inject(BatchExecutor);
  private alertService = inject(AlertService);

  readonly status = signal<BatchStatus>('idle');
  readonly busy = computed(() => this.status() === 'pending');
 
  async executeBatchTransaction(calls: BatchCall[]) {
    if (this.busy()) return;
    this.status.set('pending');
 
    try {
      await this.executor.execute(calls);
      this.status.set('success');
    } catch (e) {
      console.log(e)
      this.alertService.addAlert(toMessage(e), "danger")
      this.status.set('error');
    }
  }
}
 
function toMessage(e: unknown): string {
  if (e instanceof UserRejectedRequestError) return 'Request rejected in wallet';
  const err = e as { shortMessage?: string; message?: string };
  return err.shortMessage ?? err.message ?? 'Transaction failed';
}

