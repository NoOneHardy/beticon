import {inject, Injectable} from '@angular/core'
import {Actions, createEffect, ofType} from '@ngrx/effects'
import {GroupService} from '../services/group/group.service'
import {catchError, exhaustMap, map, of, tap} from 'rxjs'
import {
  betsSaved,
  dashboardDataLoaded,
  getLeaderboard,
  getOverviewGroups,
  groupLoaded,
  leaderboardLoaded,
  loadDashboardData,
  loadGroup,
  overviewGroupsLoaded,
  resetSaving,
  resetTournamentLoading,
  resultsSaved,
  saveBets,
  saveResults
} from './tournament.actions'
import {SnackbarService} from '../services/snackbar/snackbar.service'
import {LeaderboardService} from '../services/leaderboard/leaderboard.service'
import {DashboardService} from '../../dashboard/dashboard.service'
import {Router} from '@angular/router'

// noinspection JSUnusedGlobalSymbols
@Injectable({
  providedIn: 'root'
})
export class TournamentEffects {
  private actions$ = inject(Actions)
  private router = inject(Router)
  private groupService = inject(GroupService)
  private leaderboardService = inject(LeaderboardService)
  private snackbarService = inject(SnackbarService)
  private dashboardService = inject(DashboardService)

  getOverviewGroups = createEffect(() => this.actions$.pipe(
    ofType(getOverviewGroups),
    exhaustMap(() => {
      return this.groupService.getGroups().pipe(
        map(res => overviewGroupsLoaded({overview: res})),
        catchError(() => of(resetTournamentLoading()))
      )
    })
  ))

  selectGroup = createEffect(() => this.actions$.pipe(
    ofType(loadGroup),
    exhaustMap(action => {
      return this.groupService.getGroup(action.groupId).pipe(
        map(group => groupLoaded({group})),
        catchError(() => of(resetTournamentLoading()))
      )
    })
  ))

  saveBets = createEffect(() => this.actions$.pipe(
    ofType(saveBets),
    exhaustMap(action => {
      return this.groupService.saveBets(action.groupId, action.bets).pipe(
        map(group => {
          return betsSaved({group})
        }),
        catchError(() => {
          return of(resetSaving())
        })
      )
    })
  ))

  betsSaved = createEffect(() => this.actions$.pipe(
    ofType(betsSaved),
    tap(() => {
      this.snackbarService.addMessage({
        type: 'success',
        message: 'Erfolgreich gespeichert'
      })
      this.router.navigate(['bets'])
    })
  ), {dispatch: false})

  saveResults = createEffect(() => this.actions$.pipe(
    ofType(saveResults),
    exhaustMap(action => {
      return this.groupService.saveResults(action.groupId, action.results).pipe(
        map(group => {
          return resultsSaved({group})
        }),
        catchError(() => {
          return of(resetSaving())
        })
      )
    })
  ))

  resultsSaved = createEffect(() => this.actions$.pipe(
    ofType(resultsSaved),
    tap(() => {
      this.snackbarService.addMessage({
        type: 'success',
        message: 'Erfolgreich gespeichert'
      })
      this.router.navigate(['admin/results'])
    })
  ), {dispatch: false})

  getLeaderboard = createEffect(() => this.actions$.pipe(
    ofType(getLeaderboard),
    exhaustMap(() => {
      return this.leaderboardService.getLeaderboard().pipe(
        map(leaderboard => leaderboardLoaded({leaderboard})),
        catchError(() => of(resetTournamentLoading()))
      )
    })
  ))

  loadDashboardData = createEffect(() => this.actions$.pipe(
    ofType(loadDashboardData),
    exhaustMap(() => {
      return this.dashboardService.loadDashboardData().pipe(
        map(data => dashboardDataLoaded({data})),
        catchError(() => of(resetTournamentLoading()))
      )
    })
  ))
}
