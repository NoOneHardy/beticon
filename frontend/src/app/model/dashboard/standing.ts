import {Ranking} from '../leaderboard/ranking'

export interface Standing {
  isRanked: boolean
  ranking: number
  movement: number
  points: number
  gap: { points: number, ranking: number } | null
  rankedPlayers: number
}

export interface LeaderboardEntry extends Ranking {
  position: number
  isMe: boolean
}
