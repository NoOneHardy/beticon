import {Component, input} from '@angular/core'

@Component({
  selector: 'bet-payout-board',
  imports: [],
  templateUrl: './payout-board.component.html',
  styleUrl: './payout-board.component.scss'
})
export class PayoutBoardComponent {
  readonly shares = input.required<number[]>()
}
