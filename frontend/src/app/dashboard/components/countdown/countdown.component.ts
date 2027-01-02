import {Component, computed, input} from '@angular/core'
import {BeforeNumbers} from '../../../model/dashboard/dashboard-data'
import {countdownTo} from '../../helper/game-time'
import {GameDayPipe} from '../../pipes/game-day.pipe'

@Component({
  selector: 'bet-countdown',
  imports: [GameDayPipe],
  templateUrl: './countdown.component.html',
  styleUrl: './countdown.component.scss'
})
export class CountdownComponent {
  readonly firstKickoff = input.required<Date>()
  readonly numbers = input.required<BeforeNumbers>()
  readonly now = input.required<Date>()

  readonly left = computed(() => countdownTo(this.firstKickoff(), this.now()))
  readonly progress = computed(() => this.numbers().betsPlaced / Math.max(1, this.numbers().betsPossible) * 100)
}
