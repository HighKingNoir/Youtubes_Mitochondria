import { Component } from '@angular/core';
import { ContentPageSidebar } from '../content-page-sidebar/content-page-sidebar';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-content-page',
  imports: [RouterOutlet, ContentPageSidebar],
  templateUrl: './content-page.html',
  styleUrl: './content-page.css',
})
export class ContentPage {}
