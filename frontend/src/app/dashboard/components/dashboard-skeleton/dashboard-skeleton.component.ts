import {Component, inject} from '@angular/core'
import {ViewportService} from '../../../shared/services/viewport/viewport.service'

@Component({
  selector: 'bet-dashboard-skeleton',
  templateUrl: './dashboard-skeleton.component.html',
  styleUrl: './dashboard-skeleton.component.scss'
})
export class DashboardSkeletonComponent {
  isTwoZone = inject(ViewportService).isTwoZone
}
