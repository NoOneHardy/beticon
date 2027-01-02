export interface ScoringStatistics {
  exactBets: number
  pointsPerBet: number
  wastedJokers: number
  correctWinnerRate: number
}

export interface Statistics {
  mine: ScoringStatistics
  average: ScoringStatistics
}
