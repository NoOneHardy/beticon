import {Component, input} from '@angular/core'
import {NgOptimizedImage} from '@angular/common'

@Component({
  selector: 'bet-team-flag',
  imports: [NgOptimizedImage],
  templateUrl: './team-flag.component.html',
  styleUrl: './team-flag.component.scss'
})
export class TeamFlagComponent {
  readonly flag = input.required<string>()
}
