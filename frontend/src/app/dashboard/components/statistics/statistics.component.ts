import {DecimalPipe} from '@angular/common'
import {Component, input} from '@angular/core'
import {Statistics} from '../../../model/dashboard/statistics'

@Component({
  selector: 'bet-statistics',
  imports: [DecimalPipe],
  templateUrl: './statistics.component.html'
})
export class StatisticsComponent {
  readonly statistics = input.required<Statistics>()
}
