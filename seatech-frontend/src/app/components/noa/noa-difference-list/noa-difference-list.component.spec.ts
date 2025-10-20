import { ComponentFixture, TestBed } from '@angular/core/testing';

import { NoaDifferenceListComponent } from './noa-difference-list.component';

describe('NoaDifferenceListComponent', () => {
  let component: NoaDifferenceListComponent;
  let fixture: ComponentFixture<NoaDifferenceListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NoaDifferenceListComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(NoaDifferenceListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
