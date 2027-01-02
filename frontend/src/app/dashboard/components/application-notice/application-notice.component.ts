import {Component, computed, input} from '@angular/core'
import {DashboardData} from '../../../model/dashboard/dashboard-data'
import {FrancsPipe} from '../../pipes/francs.pipe'

@Component({
  selector: 'bet-application-notice',
  imports: [FrancsPipe],
  templateUrl: './application-notice.component.html',
  styleUrl: './application-notice.component.scss'
})
export class ApplicationNoticeComponent {
  readonly data = input.required<DashboardData>()
  readonly username = input.required<string>()

  readonly isDenied = computed(() => this.data().application.status === 'DENIED')
  readonly hasPoints = computed(() => this.data().latestResults.games.length > 0)
}
