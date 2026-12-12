import { Component, inject, Input, OnInit } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';

@Component({
  selector: 'app-first-video',
  imports: [],
  templateUrl: './first-video.html',
  styleUrl: './first-video.css',
})
export class FirstVideo implements OnInit {
  public activeModal = inject(NgbActiveModal) 

  @Input() releaseDate: string = '';
  dayBefore = ''
  twoDaysAfter = ''


  ngOnInit(): void {
    const parts = this.releaseDate.split('-');
    const releaseDateJS = new Date(
      parseInt(parts[0], 10),     
      parseInt(parts[1], 10) - 1, 
      parseInt(parts[2], 10)
    );

    const dayBefore = new Date(releaseDateJS);
    dayBefore.setDate(dayBefore.getDate() - 1);
    

    const twoDaysAfter = new Date(releaseDateJS);
    twoDaysAfter.setDate(twoDaysAfter.getDate() + 2);
    // Format the date string
    this.dayBefore = this.formatDate(dayBefore);
    this.twoDaysAfter = this.formatDate(twoDaysAfter);
  }

  private formatDate(date: Date) {
    const monthNames = [
      "Jan", "Feb", "Mar", "Apr", "May", "Jun",
      "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    ];
  
    const day = date.getDate();
    const month = monthNames[date.getMonth()];
    const year = date.getFullYear();
    const daySuffix = this.getDaySuffix(day);
  
    return `${month} ${day}${daySuffix}, ${year}`;
  }
  
  private getDaySuffix(day: number) {
    if (day >= 11 && day <= 13) {
      return "th";
    }
    const lastDigit = day % 10;
    switch (lastDigit) {
      case 1:
        return "st";
      case 2:
        return "nd";
      case 3:
        return "rd";
      default:
        return "th";
    }
  }
  
}
