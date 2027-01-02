import {createAction, props} from '@ngrx/store'
import {DashboardData} from '../../model/dashboard/dashboard-data'
import {BetForm} from '../../model/game/bet-form'
import {BetGame} from '../../model/game/bet-game'

export const openDashboard = createAction('[Dashboard] Open')
export const reloadDashboard = createAction('[Dashboard] Reload')
export const dashboardLoaded = createAction('[Dashboard] Loaded', props<{ data: DashboardData, loadedAt: Date }>())
export const dashboardLoadFailed = createAction('[Dashboard] Load Failed')

export const saveBet = createAction('[Dashboard] Save Bet', props<{ bet: BetForm }>())
export const betSaved = createAction('[Dashboard] Bet Saved', props<{ game: BetGame }>())
export const betSaveFailed = createAction('[Dashboard] Bet Save Failed', props<{
  gameId: string,
  hasKickedOff: boolean
}>())
