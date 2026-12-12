import { Component, inject, linkedSignal, OnInit, signal } from '@angular/core';
import { UserService } from '../../../../Services/User/user-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { DecimalPipe } from '@angular/common';

@Component({
  selector: 'app-rank',
  imports: [DecimalPipe],
  templateUrl: './rank.html',
  styleUrl: './rank.css',
})
export class Rank implements OnInit {
  private userService = inject(UserService)
  allActiveHype = signal(0);
  basePay = 750
  romanNumerals = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI'];
  HypeCap = [1000, 5000, 10000, 25000, 50000, 100000, 250000, 500000, 1000000, 999999999]
  Titles = ["Apprentice", "Sentinel", "Crusader", "Enforcer", "Templar", "Paladin", "Prodigy", "Titan", "Champion", "High King", "Emperor"]
  SivantisToken = "assets/SivantisToken.png"

  User = toSignal(this.userService.userProfile$, { requireSync: true });

  ngOnInit() {
    this.fetchActiveHype();
  }

  fetchActiveHype() {
    this.userService.getAllActiveHype().subscribe({
      next: (totalHype) => {
        this.allActiveHype.set(totalHype);
      },
      error: (err) => {
        console.error('Error fetching active hype:', err);
      }
    });
  }

  getUserProgress() {
    const progress = this.User().totalHype / this.rankProgression(this.User().rank) * 100
    return progress;
  }


  getActiveProgress = linkedSignal({
    source: this.allActiveHype,
    computation: () => (this.getUserProgress() + this.allActiveHype()) / this.rankProgression(this.User().rank) * 100
  });


  rankTitles(rank: number) {
    return this.Titles[rank - 1];
  }

  romanNumeral(rank: number): string {
    return this.romanNumerals[rank - 1];
  }

  rankProgression(rank: number): number {
    if (rank == 11) {
      return 999999999;
    }
    return this.HypeCap[rank - 1];
  }
}
