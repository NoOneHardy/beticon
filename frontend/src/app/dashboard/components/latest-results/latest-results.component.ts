import {Component, input} from '@angular/core'
import {DashboardData} from '../../../model/dashboard/dashboard-data'
import {ResultRowComponent} from '../result-row/result-row.component'

@Component({
  selector: 'bet-latest-results',
  imports: [ResultRowComponent],
  templateUrl: './latest-results.component.html',
  styleUrl: './latest-results.component.scss'
})
export class LatestResultsComponent {
  readonly results = input.required<DashboardData['latestResults']>()
  readonly now = input.required<Date>()
}
