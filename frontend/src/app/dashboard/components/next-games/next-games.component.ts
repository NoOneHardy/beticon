import {Component, computed, input, output} from '@angular/core'
import {RouterLink} from '@angular/router'
import {BetGame} from '../../../model/game/bet-game'
import {DashboardState} from '../../store/dashboard.feature'
import {NextGameRowComponent} from '../next-game-row/next-game-row.component'

@Component({
  selector: 'bet-next-games',
  imports: [NextGameRowComponent, RouterLink],
  templateUrl: './next-games.component.html',
  styleUrl: './next-games.component.scss'
})
export class NextGamesComponent {
  readonly title = input.required<string>()
  readonly games = input.required<BetGame[]>()
  readonly openGames = input.required<BetGame[]>()
  readonly furtherOpenGames = input.required<number>()
  readonly savings = input.required<DashboardState['savings']>()
  readonly lockedIds = input.required<ReadonlySet<string>>()
  readonly now = input.required<Date>()
  readonly busyChange = output<{ gameId: string, isBusy: boolean }>()

  readonly leadId = computed(() => this.openGames().at(0)?.id)
}
