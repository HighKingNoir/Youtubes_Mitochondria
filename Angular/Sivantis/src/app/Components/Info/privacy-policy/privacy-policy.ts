import { Component } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

@Component({
  selector: 'app-privacy-policy',
  imports: [RouterLink],
  templateUrl: './privacy-policy.html',
  styleUrl: './privacy-policy.css',
})
export class PrivacyPolicy {
  Logo = "assets/Logo.png"

  constructor(
    private activatedRoute: ActivatedRoute
  ){
    this.activatedRoute.fragment.subscribe((value) => {
      this.jumpTo(value)
    })
  }

  jumpTo(section: string | null){
    document.getElementById(section!)?.scrollIntoView({behavior: 'smooth'})
  }
}
