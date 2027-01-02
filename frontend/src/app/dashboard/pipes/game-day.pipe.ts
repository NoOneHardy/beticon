import {Pipe, PipeTransform} from '@angular/core'
import {formatDay, formatTime} from '../helper/game-time'

@Pipe({
  name: 'gameDay'
})
export class GameDayPipe implements PipeTransform {
  transform(timestamp: Date, now: Date): string {
    return `${formatDay(timestamp, now)} ${formatTime(timestamp)}`
  }
}
