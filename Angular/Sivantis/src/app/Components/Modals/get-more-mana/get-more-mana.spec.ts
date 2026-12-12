import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GetMoreMana } from './get-more-mana';

describe('GetMoreMana', () => {
  let component: GetMoreMana;
  let fixture: ComponentFixture<GetMoreMana>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GetMoreMana],
    }).compileComponents();

    fixture = TestBed.createComponent(GetMoreMana);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
