import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SelectPlatform } from './select-platform';

describe('SelectPlatform', () => {
  let component: SelectPlatform;
  let fixture: ComponentFixture<SelectPlatform>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SelectPlatform],
    }).compileComponents();

    fixture = TestBed.createComponent(SelectPlatform);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
