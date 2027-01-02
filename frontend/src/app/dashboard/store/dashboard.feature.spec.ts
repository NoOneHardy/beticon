import {Action} from '@ngrx/store'
import {DashboardData} from '../../model/dashboard/dashboard-data'
import {mockBet, mockDashboard, mockGame} from '../../model/mock/dashboard.mock'
import {betSaved, betSaveFailed, dashboardLoaded, dashboardLoadFailed, openDashboard, reloadDashboard, saveBet} from './dashboard.actions'
import {dashboardFeature, DashboardState, initialState} from './dashboard.feature'

const loadedAt = new Date('2026-06-18T17:46:00')
const loaded = (data: DashboardData = mockDashboard) => dashboardLoaded({data, loadedAt})
const save = (game: string, home: number | null, guest: number | null, joker: 1 | 2 | 3 = 1) =>
  saveBet({bet: {game, scoreTeamHome: home, scoreTeamGuest: guest, joker}})
const kickoff = '2026-06-18T18:00:00'

function stateAfter(...actions: Action[]): DashboardState {
  return actions.reduce(dashboardFeature.reducer, initialState)
}

describe('DashboardFeature', () => {
  it('should drop the data of an earlier visit when the dashboard is opened', () => {
    const state = stateAfter(loaded(), openDashboard())
    expect(state.data).toBeNull()
    expect(state.isLoading).toBe(true)
  })

  it('should keep the old data and its time when a reload fails', () => {
    const state = stateAfter(loaded(), reloadDashboard(), dashboardLoadFailed())
    expect(state).toMatchObject({data: mockDashboard, loadedAt, hasLoadFailed: true, isLoading: false})
    expect(stateAfter(loaded(), dashboardLoadFailed(), reloadDashboard(), loaded()).hasLoadFailed).toBe(false)
  })

  it('should replace the game with the saved one', () => {
    expect(stateAfter(loaded(), save('g1', 2, 0)).savings['g1']?.status).toBe('saving')

    const game = mockGame('g1', kickoff, mockBet('g1', 2, 0))
    const state = stateAfter(loaded(), save('g1', 2, 0), betSaved({game}))
    expect(state.savings['g1']?.status).toBe('saved')
    expect(state.data?.nextGames.games[0]).toEqual(game)
    expect(state.data?.jokers).toEqual(mockDashboard.jokers)
  })

  it('should give the Joker of a removed Bet back, and take it again when the Bet is restored', () => {
    const removed = [loaded(), save('g5', null, null), betSaved({game: mockGame('g5', kickoff)})]
    let state = stateAfter(...removed)
    expect(state.savings['g5']).toMatchObject({status: 'removed', removedBet: mockBet('g5', 3, 0, 2)})
    expect(state.data?.jokers.quota.remainingDoubleJokers).toBe(3)

    state = stateAfter(...removed, save('g5', 3, 0, 2), betSaved({game: mockGame('g5', kickoff, mockBet('g5', 3, 0, 2))}))
    expect(state.savings['g5']).toMatchObject({status: 'saved', removedBet: null})
    expect(state.data?.jokers.quota.remainingDoubleJokers).toBe(2)
  })

  it('should count the placed Bets before the tournament', () => {
    const before = loaded({...mockDashboard, before: {firstKickoff: null, betsPlaced: 9, betsPossible: 72}})
    const placed = betSaved({game: mockGame('g1', kickoff, mockBet('g1', 2, 0))})
    const changed = betSaved({game: mockGame('g3', kickoff, mockBet('g3', 4, 0))})
    const removed = betSaved({game: mockGame('g5', kickoff)})

    expect(stateAfter(before, placed).data?.before?.betsPlaced).toBe(10)
    expect(stateAfter(before, changed).data?.before?.betsPlaced).toBe(9)
    expect(stateAfter(before, removed).data?.before?.betsPlaced).toBe(8)
  })

  it('should keep saving until the last of several changes of a Bet is answered', () => {
    const first = betSaved({game: mockGame('g1', kickoff, mockBet('g1', 1, 2))})
    const second = betSaved({game: mockGame('g1', kickoff, mockBet('g1', 12, 2))})
    const typing = [loaded(), save('g1', 1, 2), save('g1', 12, 2)]

    expect(stateAfter(...typing, first).savings['g1']?.status).toBe('saving')
    expect(stateAfter(...typing, first, second).savings['g1']?.status).toBe('saved')
    expect(stateAfter(...typing, betSaveFailed({gameId: 'g1', hasKickedOff: false}), second).savings['g1']?.status)
      .toBe('saved')
  })

  it('should tell a failed save from one rejected because the game kicked off', () => {
    const saving = [loaded(), save('g1', 2, 0)]
    expect(stateAfter(...saving, betSaveFailed({gameId: 'g1', hasKickedOff: false})).savings['g1']?.status).toBe('failed')
    expect(stateAfter(...saving, betSaveFailed({gameId: 'g1', hasKickedOff: true})).savings['g1']?.status).toBe('locked')
  })

  it('should keep only failed saves over a reload', () => {
    const state = stateAfter(
      loaded(),
      save('g1', 2, 0), betSaveFailed({gameId: 'g1', hasKickedOff: false}),
      save('g2', 2, 0), betSaveFailed({gameId: 'g2', hasKickedOff: true}),
      loaded()
    )
    expect(Object.keys(state.savings)).toEqual(['g1'])
  })

  it('should postpone a reload that overlaps with a save, so that it cannot bring back the old Bet', () => {
    const saved = betSaved({game: mockGame('g1', kickoff, mockBet('g1', 2, 0))})

    for (const overlapping of [[reloadDashboard(), save('g1', 2, 0)], [save('g1', 2, 0), reloadDashboard()]]) {
      expect(stateAfter(loaded(), ...overlapping)).toMatchObject({isLoading: false, isReloadPending: true})
      expect(stateAfter(loaded(), ...overlapping, saved, reloadDashboard()))
        .toMatchObject({isLoading: true, isReloadPending: false})
    }
  })
})
