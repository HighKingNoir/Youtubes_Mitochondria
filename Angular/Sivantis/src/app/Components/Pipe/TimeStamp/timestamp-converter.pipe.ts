import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
    name: 'timestampConverter',
    standalone: true
})
export class TimestampConverterPipe implements PipeTransform {

  transform(timestamp: string | number | null | undefined): string {
    if (!timestamp) return '';
    let inputSeconds: number;
    if (typeof timestamp === 'string') {
      const parsedDate = Date.parse(timestamp);
      if (isNaN(parsedDate)) return timestamp; 
      inputSeconds = Math.floor(parsedDate / 1000);
    } else {
      inputSeconds = timestamp;
    }
    const currentSeconds = Math.floor(Date.now() / 1000); 
    const timeDifference = currentSeconds - inputSeconds;

    if (timeDifference < 0) return 'Just now';

    if (timeDifference < 60) {
      return timeDifference <= 1 ? "1 sec" : `${timeDifference} secs`;
    } else if (timeDifference < 3600) {
      const mins = Math.floor(timeDifference / 60);
      return mins === 1 ? "1 min" : `${mins} mins`;
    } else if (timeDifference < 86400) {
      const hrs = Math.floor(timeDifference / 3600);
      return hrs === 1 ? "1 hr" : `${hrs} hrs`;
    } else if (timeDifference < 31536000) {
      const days = Math.floor(timeDifference / 86400);
      return days === 1 ? "1 day" : `${days} days`;
    } else {
      const years = Math.floor(timeDifference / 31536000);
      return years === 1 ? "1 year" : `${years} years`;
    }
  }
}
