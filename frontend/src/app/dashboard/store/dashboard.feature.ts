import {createFeature, createReducer, createSelector, on} from '@ngrx/store'
import {BetSaving} from '../../model/dashboard/bet-saving'
import {DashboardData} from '../../model/dashboard/dashboard-data'
import {Bet} from '../../model/game/bet'
import {BetGame} from '../../model/game/bet-game'
import {betSaved, betSaveFailed, dashboardLoaded, dashboardLoadFailed, openDashboard, reloadDashboard, saveBet} from './dashboard.actions'

export interface DashboardState {
  isLoading: boolean
  isReloadPending: boolean
  hasLoadFailed: boolean
  loadedAt: Date | null
  data: DashboardData | null
  savings: Partial<Record<string, BetSaving>>
}

export const initialState: DashboardState = {
  isLoading: false,
  isReloadPending: false,
  hasLoadFailed: false,
  loadedAt: null,
  data: null,
  savings: {}
}

export const dashboardFeature = createFeature({
  name: 'dashboard',
  reducer: createReducer(
    initialState,
    on(openDashboard, (): DashboardState => ({...initialState, isLoading: true})),
    on(reloadDashboard, (state): DashboardState => {
      const isSaving = isAnySaving(state.savings)
      return {...state, isLoading: !isSaving, isReloadPending: isSaving}
    }),
    on(dashboardLoaded, (state, {data, loadedAt}): DashboardState => ({
      ...initialState,
      data,
      loadedAt,
      savings: Object.fromEntries(Object.entries(state.savings).filter(([, saving]) => saving?.status === 'failed'))
    })),
    on(dashboardLoadFailed, (state): DashboardState => ({...state, isLoading: false, hasLoadFailed: true})),
    on(saveBet, (state, {bet}): DashboardState => ({
      ...state,
      isLoading: false,
      isReloadPending: state.isReloadPending || state.isLoading,
      savings: {
        ...state.savings,
        [bet.game]: {
          status: 'saving',
          pendingRequests: (state.savings[bet.game]?.pendingRequests ?? 0) + 1,
          removedBet: null
        }
      }
    })),
    on(betSaved, (state, {game}): DashboardState => {
      const previous = state.data?.nextGames.games.find(({id}) => id === game.id)?.bet ?? null
      return {
        ...state,
        data: state.data && withSavedBet(state.data, game, previous),
        savings: withAnswer(state.savings, game.id, game.bet ? 'saved' : 'removed', game.bet ? null : previous)
      }
    }),
    on(betSaveFailed, (state, {gameId, hasKickedOff}): DashboardState => ({
      ...state,
      savings: withAnswer(state.savings, gameId, hasKickedOff ? 'locked' : 'failed', null)
    }))
  )
})

export const {
  selectData,
  selectIsLoading,
  selectHasLoadFailed,
  selectLoadedAt,
  selectSavings,
  selectIsReloadPending
} = dashboardFeature

export const selectIsSaving = createSelector(selectSavings, isAnySaving)
export const selectIsReloadDue = createSelector(
  selectIsReloadPending, selectIsSaving, (isReloadPending, isSaving) => isReloadPending && !isSaving
)

function isAnySaving(savings: DashboardState['savings']): boolean {
  return Object.values(savings).some(saving => saving?.status === 'saving')
}

function withAnswer(
  savings: DashboardState['savings'], gameId: string, answer: BetSaving['status'], removedBet: Bet | null
): DashboardState['savings'] {
  const pendingRequests = (savings[gameId]?.pendingRequests ?? 1) - 1
  return {
    ...savings,
    [gameId]: {status: pendingRequests > 0 ? 'saving' : answer, pendingRequests, removedBet}
  }
}

function withSavedBet(data: DashboardData, game: BetGame, previous: Bet | null): DashboardData {
  const quota = data.jokers.quota
  const freed = (joker: 2 | 3) => Number(previous?.joker === joker) - Number(game.bet?.joker === joker)
  return {
    ...data,
    nextGames: {
      ...data.nextGames,
      games: data.nextGames.games.map(other => other.id === game.id ? game : other)
    },
    jokers: {
      ...data.jokers,
      quota: {
        ...quota,
        remainingDoubleJokers: quota.remainingDoubleJokers + freed(2),
        remainingTripleJokers: quota.remainingTripleJokers + freed(3)
      }
    },
    before: data.before && {
      ...data.before,
      betsPlaced: data.before.betsPlaced + Number(!!game.bet) - Number(!!previous)
    }
  }
}
