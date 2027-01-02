import {inject, Injectable} from '@angular/core'
import {Actions, createEffect, ofType} from '@ngrx/effects'
import {Store} from '@ngrx/store'
import {catchError, concatMap, EMPTY, filter, groupBy, map, mergeMap, of, switchMap, takeUntil, withLatestFrom} from 'rxjs'
import {ServiceError} from '../../model/error'
import {ClockService} from '../../shared/services/clock/clock.service'
import {DashboardService} from '../dashboard.service'
import {betSaved, betSaveFailed, dashboardLoaded, dashboardLoadFailed, openDashboard, reloadDashboard, saveBet} from './dashboard.actions'
import {selectIsReloadDue, selectIsSaving} from './dashboard.feature'

const CONFLICT = 409

// noinspection JSUnusedGlobalSymbols
@Injectable({
  providedIn: 'root'
})
export class DashboardEffects {
  private actions$ = inject(Actions)
  private store = inject(Store)
  private clock = inject(ClockService)
  private dashboardService = inject(DashboardService)

  loadDashboard = createEffect(() => this.actions$.pipe(
    ofType(openDashboard, reloadDashboard),
    withLatestFrom(this.store.select(selectIsSaving)),
    switchMap(([, isSaving]) => {
      if (isSaving) return EMPTY
      return this.dashboardService.loadDashboardData().pipe(
        map(data => dashboardLoaded({data, loadedAt: this.clock.now()})),
        catchError(() => of(dashboardLoadFailed())),
        takeUntil(this.actions$.pipe(ofType(saveBet)))
      )
    })
  ))

  saveBet = createEffect(() => this.actions$.pipe(
    ofType(saveBet),
    groupBy(({bet}) => bet.game),
    mergeMap(betsOfGame$ => betsOfGame$.pipe(
      concatMap(({bet}) => this.dashboardService.saveBet(bet).pipe(
        map(game => betSaved({game})),
        catchError((error: ServiceError | null) => of(
          betSaveFailed({gameId: bet.game, hasKickedOff: error?.status === CONFLICT})
        ))
      ))
    ))
  ))

  reloadAfterSaving = createEffect(() => this.actions$.pipe(
    ofType(betSaved, betSaveFailed),
    withLatestFrom(this.store.select(selectIsReloadDue)),
    filter(([, isReloadDue]) => isReloadDue),
    map(() => reloadDashboard())
  ))
}
