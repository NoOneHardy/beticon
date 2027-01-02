import {Component, input} from '@angular/core'

@Component({
  selector: 'bet-joker-chip',
  templateUrl: './joker-chip.component.html',
  styleUrl: './joker-chip.component.scss'
})
export class JokerChipComponent {
  readonly joker = input.required<1 | 2 | 3>()
}
