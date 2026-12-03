import { LightTeam } from '../team/light-team'
import {PreviousResult} from './previous-result'

export interface PreviousGame {
  id: string
  teamHome: LightTeam
  teamGuest: LightTeam
  result: PreviousResult
  group: string
}
