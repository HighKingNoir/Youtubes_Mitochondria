import { Component } from '@angular/core';
import { LandingPageSidebar } from "../landing-page-sidebar/landing-page-sidebar";
import { RouterOutlet } from "@angular/router";

@Component({
  selector: 'app-landing-page',
  imports: [ LandingPageSidebar, RouterOutlet],
  templateUrl: './landing-page.html',
  styleUrl: './landing-page.css',
})
export class LandingPage {}
