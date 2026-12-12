import { Component, ElementRef, HostListener, inject, signal, WritableSignal } from '@angular/core';
import { ReportVideo } from '../../Modals/ReportVideo/report-video/report-video';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../Services/Alert/alert-service';
import { ChannelService } from '../../../Services/Channel/channel-service';
import { ContentService, SentVideoRequestPayload } from '../../../Services/Content/content-service';
import { ChannelMap, ContentMap, Message, MessageService } from '../../../Services/Message/message-service';
import { Rank } from '../../Modals/Rank/rank/rank';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '../../../Services/User/user-service';
import { NumberFormatPipe } from "../../Pipe/number-format.pipe";
import { TimestampConverterPipe } from "../../Pipe/TimeStamp/timestamp-converter.pipe";
import { forkJoin } from 'rxjs';
import { environment } from '../../../../Environment/environment';
import { httpResource } from '@angular/common/http';
import { RouterLink } from '@angular/router';


enum MessageEnum {
    NewUser,
    Payment,
    Refund,
    YoutubeEmails,
    RankUp,
    UpdatedPayment,
    FailedVideo,
    SuccessfulVideo,
    WarningMessage,
    ApprovedChannel,
    DisapprovedChannel,
    ChannelPayment,
    ChannelRefund,
    FailedToSendEmails,
    SentVideo,
    ChannelPendingRefund,
    ArchonPass,
    MasterPass,
    ChangeChannelName,
    UpdatedPersonalWallet,
    ChannelPendingPayment,
    PaymentCancellation
}

@Component({
  selector: 'app-messages',
  imports: [NumberFormatPipe, TimestampConverterPipe, RouterLink],
  templateUrl: './messages.html',
  styleUrl: './messages.css',
})
export class Messages {

    public alertService = inject(AlertService);
    private messageService = inject(MessageService);
    private modalService = inject(NgbModal);
    private contentService = inject(ContentService);
    private channelService = inject(ChannelService)
    private elementRef = inject(ElementRef)
    private userService = inject(UserService)

    contentMap: ContentMap = {};
    channelMap: ChannelMap = {};

  MessageEnum = MessageEnum;
  selectedEnum: WritableSignal<MessageEnum | undefined> = signal(undefined);
  messageContent: WritableSignal<Message>
  manaAmount = signal(0)
  dollarAmount = signal(0)
  totalManaAmount = signal(0)
  romanNumerals = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI'];
  Titles = ["Apprentice", "Sentinel", "Crusader", "Enforcer", "Templar", "Paladin", "Prodigy", "Titan", "Champion", "High King", "Emperor"]
  clickedCheckboxIndices: number[] = [];
  clipboardError = signal(false)
  sendVideoError = signal(false)
  sentVideoEmails = signal(false)
  processingVideoEmails = signal(false)
  failedCalls = 0
  minAWV = 0

  User = toSignal(this.userService.userProfile$, { requireSync: true });  

  private isScrollHandlerActive = false;
  private start: string | undefined = undefined
  allMessages: WritableSignal<Message[]> = signal([]);
  private lastVideo = false

  constructor(){
    this.minAWV = this.channelService.minAWV
    const defaultMessageContent = {
      messageId: '',
      transactionHash: '',
      extraInfo: [],
      hasRead: false,
      messageEnum: '',
      creationDate: '',
      userId: null,
      contentId: null,
      channelId: null,
    }
    this.messageContent = signal(defaultMessageContent)
    const storedMessage = localStorage.getItem('selectedMessage');
    if (storedMessage) {
      this.messageContent.set(JSON.parse(storedMessage));
      localStorage.removeItem('selectedMessage');
      this.selectedEnum.set(this.getEnum(this.messageContent().messageEnum))
      this.processEnums()
    }


    this.messageService.message$.subscribe(message => {
      this.messageContent.set(message)
      this.selectedEnum.set(this.getEnum(this.messageContent().messageEnum))
      this.processEnums()
      this.clickedCheckboxIndices = [];
      this.clipboardError.set(false)
      this.sendVideoError.set(false)
      this.sentVideoEmails.set(false)
      this.failedCalls = 0
    })

  }

  private unreadCountResource = httpResource<number>(
  () => {
    return {
      url: environment.BackendURL + "Message/Unread/Count", 
    };
  },
  {
    defaultValue: 0 
  }
);

  ngOnInit(): void {
    this.messageService.getAllMessages(this.start).subscribe({
      next: (data) => {
        this.allMessages.set(data);
        this.getMappings(data);
        if (data.length == 50) {
          this.start = data[data.length - 1].creationDate;
          this.isScrollHandlerActive = true
        }
        else{
          this.lastVideo = true
        }
      },
      error: () => {
      }
    });
  }

  private processEnums(){
    if(this.selectedEnum() != MessageEnum.YoutubeEmails){
      this.markAsRead()
    }
    else if(this.messageContent().extraInfo.length == 0){
      this.markAsRead()
    }
    if(this.selectedEnum() == MessageEnum.Payment || this.selectedEnum() == MessageEnum.ChannelPendingPayment){
      this.manaAmount.set(Number(this.messageContent().extraInfo[0]))
      this.dollarAmount.set(Number(this.messageContent().extraInfo[1]))
    }
    else if(this.selectedEnum() == MessageEnum.Refund){
      this.manaAmount.set(Number(this.messageContent().extraInfo[0]))
    }
    else if(this.selectedEnum() == MessageEnum.ChannelRefund || this.selectedEnum() == MessageEnum.ChannelPendingRefund){
      this.manaAmount.set(Number(this.messageContent().extraInfo[0]))
    }
    else if(this.selectedEnum() == MessageEnum.UpdatedPayment){
    this.totalManaAmount.set(Number(this.messageContent().extraInfo[0]))
      this.dollarAmount.set(Number(this.messageContent().extraInfo[1]))
      
    }
  }

  openRankModal(){
    this.modalService.open(Rank, {size: 'lg', scrollable: true,centered: true , animation: false})
  }

  getRank(rank:string): number{
    return Number(rank) - 1
  }


  getEnum(enumString: string): MessageEnum | undefined {
    return MessageEnum[enumString as keyof typeof MessageEnum];
  }

  markAsRead(){
    if(!this.messageContent().hasRead){
      this.messageService.markAsRead(this.messageContent().messageId).subscribe(() => {
        this.allMessages.update(currentMessages =>
          currentMessages.map(message =>
            message.messageId === this.messageContent().messageId
              ? {
                  ...message,
                  hasRead: true
                }
              : message 
          )
        )

        this.unreadCountResource.set(this.unreadCountResource.value()! - 1)
        if(this.unreadCountResource.value()! == 0){
          this.messageService.allMessagesRead(true);
        }
      });
    }
  } 

  reportVideo(contentID: string){
    const modalRef = this.modalService.open(ReportVideo, { size: 'md', scrollable: true, animation: false, centered: true });
    modalRef.componentInstance.contentID = contentID
  }

  videoSent(){
    if(!this.messageContent().hasRead){
      const sentVideoRequestPayload:SentVideoRequestPayload = {
        contentID: this.contentMap[this.messageContent().contentId!].contentId,
        messageID: this.messageContent().messageId
      }
      this.contentService.sentVideo(sentVideoRequestPayload).subscribe({
        next: () => {},
        error: (err) => {
          this.processingVideoEmails.set(false)
          this.alertService.addAlert(err, "danger")
          this.sentVideoEmails.set(true)
          this.sendVideoError.set(true)
          this.failedCalls++
          if(this.failedCalls < 4){
            setTimeout(() => {
              this.videoSent()
            }, 5000); 
          }
        },
        complete: () => {
          this.processingVideoEmails.set(false)
          this.sentVideoEmails.set(true)
          this.sendVideoError.set(false)
          this.allMessages.update(currentMessages =>
          currentMessages.map(message =>
            message.messageId === this.messageContent().messageId
              ? {
                  ...message,
                  hasRead: true
                }
              : message 
            )
          )
        }
      })
    }
    
  }

  stripChannelPrefix(messageEnum: string): string {
    return messageEnum.replace(/^Channel/, '');
  }

  async copyLabel(checkbox: HTMLInputElement, index: number) {
    const label = checkbox.nextElementSibling as HTMLLabelElement;
    const labelText = label.innerText;
    if (checkbox.checked) {
      this.clickedCheckboxIndices.push(index);
      try {
        await navigator.clipboard.writeText(labelText);
        this.clipboardError.set(false)
        this.alertService.addAlert(labelText + " Copied", "success")

        if (this.clickedCheckboxIndices.length === this.messageContent().extraInfo.length - 4) {
          this.processingVideoEmails.set(true)
          this.videoSent()
        }
      } catch (err) {
        this.clipboardError.set(true)
      }
    }else{
      const indexToRemove = this.clickedCheckboxIndices.indexOf(index);
      if (indexToRemove !== -1) {
        this.clickedCheckboxIndices.splice(indexToRemove, 1);
      }
    }
  }

  getNextMessages(){
    this.messageService.getAllMessages(this.start).subscribe({
      next: (data) => {
        this.allMessages.update(existingMessages => [...existingMessages, ...data]);
        this.getMappings(data);
        if (data.length == 50) {
          this.start = data[data.length - 1].creationDate;
        }
        else{
          this.lastVideo = true
        }
        this.isScrollHandlerActive = true; 
      },
      error: () => {
        this.isScrollHandlerActive = true; 
      }
    });
  }

  getMappings(data: Message[]) {
    const contentIds: string[] = [];
    const channelIds: string[] = [];

    for (const item of data) {
      if (item.contentId !== null) {
        contentIds.push(item.contentId);
      }
      if (item.channelId !== null) {
        channelIds.push(item.channelId);
      }
    }

    this.loadMappings(contentIds, channelIds);
  }

  loadMappings(contentIds: string[], channelIds: string[]): void {
    forkJoin({
      contents: this.messageService.getRelatedContent(contentIds),
      channels: this.messageService.getRelatedChannels(channelIds),
    }).subscribe({
      next: ({ contents, channels }) => {
        this.contentMap = { ...this.contentMap, ...contents };
        this.channelMap = { ...this.channelMap, ...channels };
      },
      error: (err) => {
        console.error('Error fetching lookup mappings:', err);
      },
    });
  }

  selectMessage(selectedMessage: Message) {
    this.messageService.setMessage(selectedMessage)
  }
  

  addSpaceBeforeUppercase(value: string): string {
    return value.replace(/([A-Z])/g, ' $1');
  }


  @HostListener('scroll', ['$event'])
  onScroll(event: any) {
    if (this.isScrollHandlerActive) {
      const scrollableContent = this.elementRef.nativeElement.querySelector('.sidebar');
      const windowHeight = 'innerHeight' in window ? window.innerHeight : document.documentElement.offsetHeight;
      const docHeight = scrollableContent.scrollHeight;
      const windowBottom = scrollableContent.scrollTop + windowHeight;

      if (windowBottom >= docHeight - 50) {
        this.isScrollHandlerActive = false; // Disable the event handler while loading data

        // Call your loadLatestMessages function
        if(this.lastVideo == false){
          this.getNextMessages()
        }
      }
    }
  }

}
