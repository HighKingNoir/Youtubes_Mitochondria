import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Rank } from './rank';

describe('Rank', () => {
  let component: Rank;
  let fixture: ComponentFixture<Rank>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Rank],
    }).compileComponents();

    fixture = TestBed.createComponent(Rank);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
