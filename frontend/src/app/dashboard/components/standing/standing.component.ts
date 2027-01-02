import {Component, computed, inject, input} from '@angular/core'
import {RouterLink} from '@angular/router'
import {LeaderboardEntry, Standing} from '../../../model/dashboard/standing'
import {ViewportService} from '../../../shared/services/viewport/viewport.service'

@Component({
  selector: 'bet-standing',
  imports: [RouterLink],
  templateUrl: './standing.component.html',
  styleUrl: './standing.component.scss'
})
export class StandingComponent {
  private isTwoZone = inject(ViewportService).isTwoZone

  readonly standing = input.required<Standing>()
  readonly leaderboard = input.required<LeaderboardEntry[]>()
  readonly hasResults = input.required<boolean>()

  readonly entries = computed(() => {
    const own = this.leaderboard().find(({isMe}) => isMe)?.position ?? 0
    const shown = this.leaderboard().filter(({position}) =>
      this.isTwoZone() || position <= 3 || Math.abs(position - own) <= 1
    )
    return shown.map((entry, i) => ({...entry, isAfterGap: i > 0 && entry.position - shown[i - 1].position > 1}))
  })

  readonly movement = computed(() => {
    const places = this.standing().movement
    const count = Math.abs(places)
    return {
      count,
      isUp: places > 0,
      text: `${count === 1 ? 'Platz' : 'Plätze'} ${places > 0 ? 'gewonnen' : 'verloren'}`
    }
  })
}
