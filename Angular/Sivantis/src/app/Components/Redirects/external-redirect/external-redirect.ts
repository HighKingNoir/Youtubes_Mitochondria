import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AlertService } from '../../../Services/Alert/alert-service';


@Component({
  selector: 'app-external-redirect',
  imports: [],
  templateUrl: './external-redirect.html',
  styleUrl: './external-redirect.css',
})
export class ExternalRedirect implements OnInit {
    public alertService = inject(AlertService);
    private router = inject(Router);
    private activatedRoute = inject(ActivatedRoute);



  ngOnInit(): void {
    this.activatedRoute.paramMap.subscribe((params) => {
      const externalUrl = params.get('externalUrl');
      if (externalUrl) {
        window.location.href = externalUrl;
      } else {
        this.alertService.addAlert("Unable to navigate to twitch", "danger")
        this.router.navigate(['/Create/Channel']);
      }
    });
  }

}
