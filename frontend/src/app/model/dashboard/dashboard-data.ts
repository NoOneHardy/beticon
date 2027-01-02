import {BetGame} from '../game/bet-game'
import {Application} from './application'
import {Jackpot} from './jackpot'
import {JokerStatus} from './joker-status'
import {LeaderboardEntry, Standing} from './standing'
import {Statistics} from './statistics'

export interface DashboardData {
  phase: 'BEFORE' | 'RUNNING' | 'FINISHED'
  application: Application
  host: HostCounts | null
  nextGames: { games: BetGame[], furtherOpenGames: number }
  gamesInPlay: BetGame[]
  latestResults: { points: number, games: LatestResult[] }
  jokers: JokerStatus
  standing: Standing
  leaderboard: LeaderboardEntry[]
  statistics: Statistics
  jackpot: Jackpot
  before: BeforeNumbers | null
  finished: FinishedNumbers | null
}

export interface HostCounts {
  openApplications: number
  gamesWithoutResult: number
}

export interface LatestResult extends BetGame {
  isModified: boolean
}

export interface BeforeNumbers {
  firstKickoff: Date | null
  betsPlaced: number
  betsPossible: number
}

export interface FinishedNumbers {
  bestBet: BetGame | null
  betsPlaced: number
  games: number
}
