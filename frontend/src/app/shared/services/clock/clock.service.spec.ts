import {TestBed} from '@angular/core/testing'
import {ClockService} from './clock.service'

describe('ClockService', () => {
  beforeEach(() => vi.useFakeTimers({now: new Date('2026-06-18T15:46:00Z')}))
  afterEach(() => vi.useRealTimers())

  it('should show the wall time of the tournament and keep ticking', () => {
    const clock = TestBed.inject(ClockService)
    expect(clock.now()).toEqual(new Date('2026-06-18T17:46:00'))

    vi.advanceTimersByTime(60_000)
    expect(clock.now()).toEqual(new Date('2026-06-18T17:47:00'))
  })
})
