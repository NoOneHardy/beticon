import {DestroyRef, inject, Injectable, signal} from '@angular/core'
import {DOCUMENT} from '@angular/common'

const TICK_MS = 5000

@Injectable({
  providedIn: 'root'
})
export class ClockService {
  private document = inject(DOCUMENT)

  // kick-offs come without a time zone and are parsed as local time, so the clock shows the tournament's wall time
  private readonly time = signal(tournamentTime())
  readonly now = this.time.asReadonly()

  constructor() {
    const tick = () => this.time.set(tournamentTime())
    const interval = setInterval(tick, TICK_MS)
    this.document.addEventListener('visibilitychange', tick)
    inject(DestroyRef).onDestroy(() => {
      clearInterval(interval)
      this.document.removeEventListener('visibilitychange', tick)
    })
  }
}

function tournamentTime(): Date {
  return new Date(new Date().toLocaleString('sv-SE', {timeZone: 'Europe/Zurich'}).replace(' ', 'T'))
}
