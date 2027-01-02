import {Component, computed, inject, input, signal} from '@angular/core'
import {LatestResult} from '../../../model/dashboard/dashboard-data'
import {ViewportService} from '../../../shared/services/viewport/viewport.service'
import {formatScoreline} from '../../helper/scoreline'
import {GameDayPipe} from '../../pipes/game-day.pipe'
import {JokerChipComponent} from '../joker-chip/joker-chip.component'
import {TeamFlagComponent} from '../team-flag/team-flag.component'

@Component({
  selector: 'bet-result-row',
  imports: [GameDayPipe, JokerChipComponent, TeamFlagComponent],
  templateUrl: './result-row.component.html',
  styleUrl: './result-row.component.scss'
})
export class ResultRowComponent {
  private isTwoZone = inject(ViewportService).isTwoZone

  readonly game = input.required<LatestResult>()
  readonly now = input.required<Date>()

  readonly isOpen = signal(false)
  readonly showsBreakdown = computed(() => this.isTwoZone() || this.isOpen())
  readonly showsToggle = computed(() => !this.isTwoZone())

  readonly points = computed(() => this.game().bet?.points?.total ?? 0)
  readonly hasWastedJoker = computed(() => (this.game().bet?.joker ?? 1) > 1 && this.points() === 0)
  readonly parts = computed(() => {
    const points = this.game().bet?.points
    return [
      {label: 'Tendenz', points: points?.correctWinner ?? 0, most: 5},
      {label: 'Heimtore', points: points?.correctGoalsHome ?? 0, most: 2},
      {label: 'Gasttore', points: points?.correctGoalsGuest ?? 0, most: 2},
      {label: 'Anzahl Tore', points: points?.correctGoalsTotal ?? 0, most: 1}
    ]
  })
  readonly summary = computed(() => {
    const {bet, result} = this.game()
    const ownBet = bet ? `Dein Tipp ${formatScoreline(bet)}` : 'Kein Tipp'
    return `${ownBet}, Resultat ${formatScoreline(result)}, ${String(this.points())} Punkte.`
  })
  readonly lines = computed(() => {
    const {teamHome, teamGuest, bet, result} = this.game()
    return [
      {team: teamHome, bet: bet?.scoreTeamHome, goals: result?.scoreTeamHome, isHit: !!bet?.points?.correctGoalsHome},
      {team: teamGuest, bet: bet?.scoreTeamGuest, goals: result?.scoreTeamGuest, isHit: !!bet?.points?.correctGoalsGuest}
    ]
  })
}
