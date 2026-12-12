import { Component, inject } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';

@Component({
  selector: 'app-get-more-mana',
  imports: [],
  templateUrl: './get-more-mana.html',
  styleUrl: './get-more-mana.css',
})
export class GetMoreMana {

  public activeModal = inject(NgbActiveModal);

}
