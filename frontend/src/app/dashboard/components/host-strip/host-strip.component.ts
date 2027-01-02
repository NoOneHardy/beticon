import {Component, input} from '@angular/core'
import {RouterLink} from '@angular/router'
import {HostCounts} from '../../../model/dashboard/dashboard-data'

@Component({
  selector: 'bet-host-strip',
  imports: [RouterLink],
  templateUrl: './host-strip.component.html',
  styleUrl: './host-strip.component.scss'
})
export class HostStripComponent {
  readonly counts = input.required<HostCounts>()
}
