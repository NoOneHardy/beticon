import {ComponentFixture, TestBed} from '@angular/core/testing'

import {DashboardComponent} from './dashboard.component'
import {provideMockStore} from '@ngrx/store/testing'

describe('DashboardComponent', () => {
  let component: DashboardComponent
  let fixture: ComponentFixture<DashboardComponent>

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideMockStore()]
    })
      .compileComponents()

    fixture = TestBed.createComponent(DashboardComponent)
    component = fixture.componentInstance
    fixture.detectChanges()
  })

  it('should create', () => {
    expect(component).toBeTruthy()
  })

  it('should not claim that the user is unconfirmed when the dashboard data could not be loaded', () => {
    const element = fixture.nativeElement as HTMLElement
    expect(element.textContent).toContain('Deine Position')
    expect(element.textContent).not.toContain('noch nicht bestätigt')
  })
})
