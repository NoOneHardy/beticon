import {TestBed} from '@angular/core/testing'
import {provideRouter} from '@angular/router'
import {provideMockActions} from '@ngrx/effects/testing'
import {Action} from '@ngrx/store'
import {Observable, of, throwError} from 'rxjs'
import {DashboardService} from '../../dashboard/dashboard.service'
import {GroupService} from '../services/group/group.service'
import {LeaderboardService} from '../services/leaderboard/leaderboard.service'
import {SnackbarService} from '../services/snackbar/snackbar.service'
import {getLeaderboard, getOverviewGroups, loadDashboardData, loadGroup, resetTournamentLoading} from './tournament.actions'
import {TournamentEffects} from './tournament.effects'

describe('TournamentEffects', () => {
  it.each([
    {effect: 'getOverviewGroups', action: getOverviewGroups()},
    {effect: 'selectGroup', action: loadGroup({groupId: 'group-1'})},
    {effect: 'getLeaderboard', action: getLeaderboard()},
    {effect: 'loadDashboardData', action: loadDashboardData()}
  ] as const)('should finish loading when $effect fails', ({effect, action}) => {
    const failingRequest = () => throwError(() => null)
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideMockActions(() => of(action)),
        {provide: GroupService, useValue: {getGroups: failingRequest, getGroup: failingRequest}},
        {provide: LeaderboardService, useValue: {getLeaderboard: failingRequest}},
        {provide: DashboardService, useValue: {loadDashboardData: failingRequest}},
        {provide: SnackbarService, useValue: {}}
      ]
    })
    const emitted: Action[] = []

    const effect$: Observable<Action> = TestBed.inject(TournamentEffects)[effect]
    effect$.subscribe({
      next: result => emitted.push(result),
      error: () => undefined
    })

    expect(emitted).toEqual([resetTournamentLoading()])
  })
})
