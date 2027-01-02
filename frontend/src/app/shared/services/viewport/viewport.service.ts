import {computed, Injectable, Signal, signal} from '@angular/core'

@Injectable({
  providedIn: 'root'
})
export class ViewportService {
  // private readonly xs = 576
  // private readonly s = 768
  private readonly twoZones = 900
  private readonly m = 992
  // private readonly l = 1200
  // private readonly xl = 1400

  readonly viewportWidth = signal(window.innerWidth)

  constructor() {
    window.addEventListener('resize', () => {
      this.viewportWidth.set(window.innerWidth)
    })
  }

  // public isVpXSorLess: Signal<boolean> = computed(() => this.viewportWidth() <= this.xs)
  // public isVpSorLess: Signal<boolean> = computed(() => this.viewportWidth() <= this.s)
  public readonly isVPMorSmaller: Signal<boolean> = computed(() => this.viewportWidth() <= this.m)
  public readonly isTwoZone: Signal<boolean> = computed(() => this.viewportWidth() >= this.twoZones)
  // public isVpLorLess: Signal<boolean> = computed(() => this.viewportWidth() <= this.l)
  // public isVpXLorLess: Signal<boolean> = computed(() => this.viewportWidth() <= this.xl)
  // public isVpXXLorLess: Signal<boolean> = computed(() => this.viewportWidth() > this.xl)
}
