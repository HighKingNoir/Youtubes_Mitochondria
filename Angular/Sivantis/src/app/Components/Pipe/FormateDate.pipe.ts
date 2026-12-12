import { Pipe, PipeTransform } from '@angular/core';


@Pipe({
    name: 'formateDate',
    standalone: true
})
export class FormateDatePipe implements PipeTransform {
  transform(dateString: string | null | undefined): string {
    if (!dateString) return '';

    const parts = dateString.split('-');
    if (parts.length !== 3) return dateString;

    const year = parseInt(parts[0], 10);
    const monthIndex = parseInt(parts[1], 10) - 1; 
    const day = parseInt(parts[2], 10);

    const monthNames = [
      'Jan', 'Feb', 'March', 'April', 'May', 'June', 'July',
      'Aug', 'Sept', 'Oct', 'Nov', 'Dec'
    ];
    
    const month = monthNames[monthIndex];
    const daySuffix = this.getDaySuffix(day);

    return `${month} ${day}${daySuffix}, ${year}`;
  }

  private getDaySuffix(day: number): string {
    if (day >= 11 && day <= 13) {
      return 'th';
    }

    switch (day % 10) {
      case 1:
        return 'st';
      case 2:
        return 'nd';
      case 3:
        return 'rd';
      default:
        return 'th';
    }
  }
}