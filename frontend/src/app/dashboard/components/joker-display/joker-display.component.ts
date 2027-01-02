import {Component, computed, input} from '@angular/core'
import {RouterLink} from '@angular/router'
import {JokerStatus} from '../../../model/dashboard/joker-status'

@Component({
  selector: 'bet-joker-display',
  imports: [RouterLink],
  templateUrl: './joker-display.component.html',
  styleUrl: './joker-display.component.scss'
})
export class JokerDisplayComponent {
  readonly jokers = input.required<JokerStatus>()

  readonly warning = computed(() => {
    const {quota, groupStageGamesOpenForBetting: games, isRunningOut} = this.jokers()
    const unused = quota.remainingDoubleJokers + quota.remainingTripleJokers
    if (!isRunningOut || unused === 0) return null
    return `Nur noch ${String(games)} ${games === 1 ? 'Gruppenspiel' : 'Gruppenspiele'} für ${unused === 1 ? 'deinen Joker' : `deine ${String(unused)} Joker`}`
  })
}
