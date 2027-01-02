import {Component, computed, input} from '@angular/core'
import {Jackpot} from '../../../model/dashboard/jackpot'
import {Standing} from '../../../model/dashboard/standing'
import {FrancsPipe} from '../../pipes/francs.pipe'

@Component({
  selector: 'bet-final-ranking',
  imports: [FrancsPipe],
  templateUrl: './final-ranking.component.html',
  styleUrl: './final-ranking.component.scss'
})
export class FinalRankingComponent {
  readonly standing = input.required<Standing>()
  readonly jackpot = input.required<Jackpot>()

  readonly payout = computed(() => this.jackpot().paidPlaces.find(({winner}) => winner?.isMe)?.amount)
}
