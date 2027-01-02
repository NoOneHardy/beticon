import {DashboardData, LatestResult} from '../dashboard/dashboard-data'
import {LeaderboardEntry} from '../dashboard/standing'
import {Bet} from '../game/bet'
import {BetGame} from '../game/bet-game'

export function mockBet(gameId: string, home: number, guest: number, joker: 1 | 2 | 3 = 1): Bet {
  return {id: `bet-${gameId}`, gameId, scoreTeamHome: home, scoreTeamGuest: guest, joker, points: null}
}

export function mockGame(id: string, timestamp: string, bet: Bet | null = null): BetGame {
  const team = (side: string) => ({
    id: `${id}-${side}`, name: `${side} ${id}`, shortName: side, flag: '/flag.png', previousGames: []
  })
  return {
    id,
    timestamp: timestamp as unknown as Date,
    teamHome: team('Heim'),
    teamGuest: team('Gast'),
    result: null,
    bet,
    groupId: 'group-1',
    groupName: 'Gruppe B'
  }
}

export function mockResult(id: string, home: number, guest: number, bet: Bet | null = null): LatestResult {
  return {
    ...mockGame(id, '2026-06-17T21:00:00', bet),
    result: {id: `result-${id}`, gameId: id, scoreTeamHome: home, scoreTeamGuest: guest},
    isModified: false
  }
}

export function mockEntry(position: number, username: string, points: number, isMe = false): LeaderboardEntry {
  return {
    id: username, username, points, avatar: null, ranking: position, prevRanking: position, position, isMe
  }
}

const statistics = {exactBets: 4, pointsPerBet: 3.9, wastedJokers: 1, correctWinnerRate: 58}

// five next Games, the clock of the tests shows 2026-06-18 17:46
export const mockDashboard: DashboardData = {
  phase: 'RUNNING',
  application: {status: 'APPROVED', payment: null},
  host: null,
  nextGames: {
    games: [
      mockGame('g1', '2026-06-18T18:00:00'),
      mockGame('g2', '2026-06-18T21:00:00'),
      mockGame('g3', '2026-06-19T15:00:00', mockBet('g3', 2, 1)),
      mockGame('g4', '2026-06-19T18:00:00'),
      mockGame('g5', '2026-06-20T21:00:00', mockBet('g5', 3, 0, 2))
    ],
    furtherOpenGames: 7
  },
  gamesInPlay: [mockGame('p1', '2026-06-18T16:00:00', mockBet('p1', 2, 0))],
  latestResults: {
    points: 20,
    games: [
      mockResult('r1', 2, 1, {
        ...mockBet('r1', 2, 1, 2),
        points: {
          correctWinner: 5, correctGoalsHome: 2, correctGoalsGuest: 2, correctGoalsTotal: 1, joker: 2, total: 20
        }
      })
    ]
  },
  jokers: {
    quota: {remainingDoubleJokers: 2, remainingTripleJokers: 1, doubleJokerLimit: 3, tripleJokerLimit: 1},
    groupStageGamesOpenForBetting: 36,
    isRunningOut: false
  },
  standing: {isRanked: true, ranking: 7, movement: 2, points: 134, gap: {points: 3, ranking: 6}, rankedPlayers: 24},
  leaderboard: [
    mockEntry(1, 'Tobi', 163), mockEntry(2, 'Sandra', 158), mockEntry(3, 'Max', 151), mockEntry(4, 'Alex', 144),
    mockEntry(5, 'Jonas', 141), mockEntry(6, 'Fabienne', 137), mockEntry(7, 'Lena', 134, true),
    mockEntry(8, 'Chrigu', 131), mockEntry(9, 'Nadine', 126), mockEntry(10, 'Marco', 122)
  ],
  statistics: {mine: statistics, average: {...statistics, pointsPerBet: 3.4}},
  jackpot: {
    amount: 240,
    players: 24,
    fee: 10,
    paidPlaces: [
      {place: 1, share: 40, amount: 96, winner: null},
      {place: 2, share: 25, amount: 60, winner: null},
      {place: 3, share: 20, amount: 48, winner: null},
      {place: 4, share: 10, amount: 24, winner: null},
      {place: 5, share: 5, amount: 12.5, winner: null}
    ]
  },
  before: null,
  finished: null
}
