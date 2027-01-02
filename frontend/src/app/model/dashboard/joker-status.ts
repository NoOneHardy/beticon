import {JokerQuota} from '../group/joker-quota'

export interface JokerStatus {
  quota: JokerQuota
  groupStageGamesOpenForBetting: number
  isRunningOut: boolean
}
