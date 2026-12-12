import { Component, inject, Input, signal, WritableSignal } from '@angular/core';
import { config } from '../../../../Services/Blockchain/Config/config';
import { GetMoreMana } from '../../get-more-mana/get-more-mana';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { watchConnection } from '@wagmi/core';
import { ConnectWalletService } from '../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { AddressShortenerPipe } from '../../../Pipe/address-shortener.pipe';
import { NumberFormatPipe } from '../../../Pipe/number-format.pipe';
import { ChannelServiceContract } from '../../../../Services/Blockchain/SmartContracts/Channel/channel-service-contract';
import { parseEther } from 'viem';

@Component({
  selector: 'app-fund-channel',
  imports: [ReactiveFormsModule, AddressShortenerPipe, NumberFormatPipe],
  templateUrl: './fund-channel.html',
  styleUrl: './fund-channel.css',
})
export class FundChannel {
  private channelServiceContract = inject(ChannelServiceContract); 
  public activeModal = inject(NgbActiveModal);
  private connectWalletService = inject(ConnectWalletService);
  private modalService = inject(NgbModal)

  loading = signal(false);
  connectedWallet:WritableSignal<string | undefined> = signal(undefined);
  accountbalance = signal(0)
  isClicked = signal(false);
  @Input() channelId = ''
  @Input() channelName = ''
  
  manaForm: FormGroup 
  amountOfMana:FormControl = new FormControl('',Validators.required)

  constructor(){
    this.manaForm = new FormGroup({
      amountOfMana : this.amountOfMana,
    })
      this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
      if(this.connectedWallet()){
        this.getAccountbalance()
      }
      watchConnection(config, {
        onChange: (account) => { 
          const address = account.address;
          if (address) {
            this.connectedWallet.set(address)
            this.getAccountbalance()
          }else{
            this.connectedWallet.set(undefined)
          }
        },
      });
  }


  

  toggleClick() {
    if(!this.connectWalletService.isConnected()){
      this.connectedWallet.set(undefined)
      return
    }
    this.isClicked.set(true);
  }

  disconnect(){
    this.connectWalletService.disconnectAccount().then(() =>{
      this.connectedWallet.set(undefined)
      this.activeModal.close('connecting Wallet')
    })
  }

  fundChannel(){
    if(!this.connectWalletService.isConnected()){
      this.connectedWallet.set(undefined)
      return
    }
    const amountStr = this.manaForm.get('amountOfMana')?.value?.toString() || '0';
    const manaInWei = parseEther(amountStr);
    this.channelServiceContract.callfundChannel(this.channelId, manaInWei).then((success) => {
      if(success){
        this.activeModal.close('fund successful')
      }
    })
  }

  getAccountbalance(){
    if(this.connectedWallet()){
      this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance => {
        this.accountbalance.set(balance)
      })
    } 
  }


  getMoreMana() {
    this.modalService.open(GetMoreMana, { size: 'md', scrollable: true, centered: true, animation: false, })
  }
}
