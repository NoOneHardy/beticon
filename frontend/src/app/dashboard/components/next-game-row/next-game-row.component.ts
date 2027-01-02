import {LiveAnnouncer} from '@angular/cdk/a11y'
import {Component, computed, effect, ElementRef, inject, input, linkedSignal, output, signal, untracked, viewChild} from '@angular/core'
import {Store} from '@ngrx/store'
import {BetSaving} from '../../../model/dashboard/bet-saving'
import {Bet} from '../../../model/game/bet'
import {BetGame} from '../../../model/game/bet-game'
import {GameDayPipe} from '../../pipes/game-day.pipe'
import {saveBet} from '../../store/dashboard.actions'
import {JokerChipComponent} from '../joker-chip/joker-chip.component'
import {TeamFlagComponent} from '../team-flag/team-flag.component'
import {announcement, Digits, isComplete, isEmpty, isSameScoreline, onlyDigits, rowState, statusText, toDigits} from './next-game-row'

@Component({
  selector: 'bet-next-game-row',
  imports: [GameDayPipe, JokerChipComponent, TeamFlagComponent],
  templateUrl: './next-game-row.component.html',
  styleUrl: './next-game-row.component.scss'
})
export class NextGameRowComponent {
  private store = inject(Store)
  private announcer = inject(LiveAnnouncer)

  readonly game = input.required<BetGame>()
  readonly saving = input<BetSaving>()
  readonly isLocked = input.required<boolean>()
  readonly isLead = input.required<boolean>()
  readonly now = input.required<Date>()
  readonly busyChange = output<boolean>()

  private readonly homeBox = viewChild.required<ElementRef<HTMLInputElement>>('homeBox')
  private readonly hasFocus = signal(false)
  private readonly restoredJoker = signal<Bet['joker'] | null>(null)

  private readonly draft = linkedSignal<Bet | null, Digits>({
    source: () => this.game().bet,
    computation: (bet, previous) => previous && !isSameScoreline(previous.value, previous.source)
      ? previous.value
      : toDigits(bet)
  })
  readonly digits = computed(() => this.isLocked() ? toDigits(this.game().bet) : this.draft())
  readonly state = computed(() => this.isLocked() ? 'locked' : rowState(this.draft(), this.game().bet, this.saving()))
  readonly status = computed(() => statusText(this.state(), this.game().bet, this.saving()))
  readonly name = computed(() => `${this.game().teamHome.name} gegen ${this.game().teamGuest.name}`)
  readonly needsSecondLine = computed(() => ['editing', 'removed', 'failed'].includes(this.state()))

  private readonly savingStatus = computed(() => this.isLocked() ? 'locked' : this.saving()?.status)

  constructor() {
    effect(() => this.busyChange.emit(this.hasFocus() || !isSameScoreline(this.draft(), this.game().bet)))

    let previousStatus: BetSaving['status'] | undefined
    let isFirstRun = true
    effect(() => {
      const status = this.savingStatus()
      if (!isFirstRun && status !== previousStatus) untracked(() => this.announce(status))
      previousStatus = status
      isFirstRun = false
    })
  }

  enter(side: keyof Digits, box: HTMLInputElement): void {
    const value = onlyDigits(box.value)
    if (value !== box.value) box.value = value
    this.draft.update(draft => ({...draft, [side]: value}))
    if (isEmpty(this.draft())) this.restoredJoker.set(null)

    const bet = this.game().bet
    const isSaving = this.saving()?.status === 'saving'
    if (isEmpty(this.draft()) ? !!bet || isSaving : isComplete(this.draft())) this.save()
  }

  save(): void {
    const {home, guest} = this.draft()
    this.store.dispatch(saveBet({
      bet: {
        game: this.game().id,
        scoreTeamHome: home === '' ? null : Number(home),
        scoreTeamGuest: guest === '' ? null : Number(guest),
        joker: isEmpty(this.draft()) ? 1 : this.game().bet?.joker ?? this.restoredJoker() ?? 1
      }
    }))
  }

  undo(removed: Bet): void {
    this.draft.set(toDigits(removed))
    this.restoredJoker.set(removed.joker)
    this.save()
    this.homeBox().nativeElement.focus()
  }

  onFocus(box: HTMLInputElement): void {
    this.hasFocus.set(true)
    box.select()
  }

  onBlur(): void {
    this.hasFocus.set(false)
  }

  private announce(status: BetSaving['status'] | undefined): void {
    const isRestored = status === 'saved' && this.restoredJoker() !== null
    const message = isRestored
      ? 'Tipp wiederhergestellt'
      : announcement(status, this.name(), this.game().bet, this.saving())
    if (isRestored) this.restoredJoker.set(null)
    if (message) void this.announcer.announce(message)
  }
}
