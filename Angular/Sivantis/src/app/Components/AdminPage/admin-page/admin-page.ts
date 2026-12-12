import { Component } from '@angular/core';
import { AdminPageSidebar } from '../admin-page-sidebar/admin-page-sidebar';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-admin-page',
  imports: [AdminPageSidebar, RouterOutlet],
  templateUrl: './admin-page.html',
  styleUrl: './admin-page.css',
})
export class AdminPage {}
