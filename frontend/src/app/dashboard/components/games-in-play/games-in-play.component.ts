import {Component, input} from '@angular/core'
import {BetGame} from '../../../model/game/bet-game'
import {formatTime} from '../../helper/game-time'
import {JokerChipComponent} from '../joker-chip/joker-chip.component'
import {TeamFlagComponent} from '../team-flag/team-flag.component'

@Component({
  selector: 'bet-games-in-play',
  imports: [JokerChipComponent, TeamFlagComponent],
  templateUrl: './games-in-play.component.html',
  styleUrl: './games-in-play.component.scss'
})
export class GamesInPlayComponent {
  readonly games = input.required<BetGame[]>()
  protected readonly formatTime = formatTime
}
