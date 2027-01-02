import {Component, input} from '@angular/core'
import {Jackpot} from '../../../model/dashboard/jackpot'
import {FrancsPipe} from '../../pipes/francs.pipe'

@Component({
  selector: 'bet-jackpot',
  imports: [FrancsPipe],
  templateUrl: './jackpot.component.html',
  styleUrl: './jackpot.component.scss'
})
export class JackpotComponent {
  readonly jackpot = input.required<Jackpot>()
  readonly isWon = input(false)
}
