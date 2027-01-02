import {Component, computed, input} from '@angular/core'
import {RouterLink} from '@angular/router'
import {FinishedNumbers} from '../../../model/dashboard/dashboard-data'
import {ScoringStatistics} from '../../../model/dashboard/statistics'
import {formatScoreline} from '../../helper/scoreline'

@Component({
  selector: 'bet-tournament-numbers',
  imports: [RouterLink],
  templateUrl: './tournament-numbers.component.html'
})
export class TournamentNumbersComponent {
  readonly numbers = input.required<FinishedNumbers>()
  readonly statistics = input.required<ScoringStatistics>()

  readonly bestBet = computed(() => {
    const game = this.numbers().bestBet
    if (!game?.bet) return null
    const {bet, result, teamHome, teamGuest} = game
    return {
      points: bet.points?.total ?? 0,
      game: `${teamHome.name} ${formatScoreline(result)} ${teamGuest.name}`
        + (bet.joker > 1 ? `, Joker ×${String(bet.joker)}` : '')
    }
  })
}
