import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TournamentFeed } from './tournament-feed';

describe('TournamentFeed', () => {
  let component: TournamentFeed;
  let fixture: ComponentFixture<TournamentFeed>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TournamentFeed],
    }).compileComponents();

    fixture = TestBed.createComponent(TournamentFeed);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
