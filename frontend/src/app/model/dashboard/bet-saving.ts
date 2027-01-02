import {Bet} from '../game/bet'

export interface BetSaving {
  status: 'saving' | 'saved' | 'removed' | 'failed' | 'locked'
  pendingRequests: number
  removedBet: Bet | null
}
