import {TestBed} from '@angular/core/testing'
import {provideEffects} from '@ngrx/effects'
import {Action, provideState, provideStore, Store} from '@ngrx/store'
import {Observable, Subject, throwError} from 'rxjs'
import {DashboardData} from '../../model/dashboard/dashboard-data'
import {BetForm} from '../../model/game/bet-form'
import {BetGame} from '../../model/game/bet-game'
import {mockBet, mockDashboard, mockGame} from '../../model/mock/dashboard.mock'
import {DashboardService} from '../dashboard.service'
import {openDashboard, reloadDashboard, saveBet} from './dashboard.actions'
import {DashboardEffects} from './dashboard.effects'
import {dashboardFeature, DashboardState} from './dashboard.feature'

const bet = (game: string, home: number): BetForm => ({game, scoreTeamHome: home, scoreTeamGuest: 0, joker: 1})
const saved = (id: string, home: number) => mockGame(id, '2026-06-18T18:00:00', mockBet(id, home, 0))

describe('DashboardEffects', () => {
  let loads: Subject<DashboardData>[]
  let saves: { bet: BetForm, response: Subject<BetGame> }[]
  let service: { loadDashboardData: () => Observable<DashboardData>, saveBet: (bet: BetForm) => Observable<BetGame> }

  beforeEach(() => {
    loads = []
    saves = []
    service = {
      loadDashboardData: () => {
        loads.push(new Subject())
        return loads[loads.length - 1]
      },
      saveBet: form => {
        const response = new Subject<BetGame>()
        saves.push({bet: form, response})
        return response
      }
    }
    TestBed.configureTestingModule({
      providers: [
        provideStore(),
        provideState(dashboardFeature),
        provideEffects(DashboardEffects),
        {provide: DashboardService, useValue: service}
      ]
    })
  })

  const dispatch = (action: Action) => TestBed.inject(Store).dispatch(action)
  const state = (): DashboardState => TestBed.inject(Store).selectSignal(dashboardFeature.selectDashboardState)()

  function openLoadedDashboard(): void {
    dispatch(openDashboard())
    loads[0].next(mockDashboard)
    loads[0].complete()
  }

  function answer(index: number, game: BetGame): void {
    saves[index].response.next(game)
    saves[index].response.complete()
  }

  it('should load the dashboard', () => {
    openLoadedDashboard()
    expect(state()).toMatchObject({data: mockDashboard, isLoading: false, hasLoadFailed: false})
    expect(state().loadedAt).toBeInstanceOf(Date)
  })

  it('should report a failed load', () => {
    service.loadDashboardData = () => throwError(() => null)
    dispatch(openDashboard())
    expect(state()).toMatchObject({data: null, isLoading: false, hasLoadFailed: true})
  })

  it('should send the changes of one Bet one after the other, without waiting for those of other games', () => {
    openLoadedDashboard()
    dispatch(saveBet({bet: bet('g1', 1)}))
    dispatch(saveBet({bet: bet('g1', 12)}))
    dispatch(saveBet({bet: bet('g2', 3)}))
    expect(saves.map(save => save.bet)).toEqual([bet('g1', 1), bet('g2', 3)])

    answer(0, saved('g1', 1))
    expect(saves[2].bet).toEqual(bet('g1', 12))
    answer(2, saved('g1', 12))
    expect(state().data?.nextGames.games[0].bet?.scoreTeamHome).toBe(12)
  })

  it.each([
    {status: 409, expected: 'locked'},
    {status: 400, expected: 'failed'},
    {status: undefined, expected: 'failed'}
  ])('should mark a save rejected with status $status as $expected', ({status, expected}) => {
    openLoadedDashboard()
    dispatch(saveBet({bet: bet('g1', 1)}))
    saves[0].response.error(status ? {status} : null)
    expect(state().savings['g1']?.status).toBe(expected)
  })

  it('should drop a load that overlaps with a save and load again once the Bet is saved', () => {
    openLoadedDashboard()
    dispatch(reloadDashboard())
    dispatch(saveBet({bet: bet('g1', 2)}))
    loads[1].next(mockDashboard)
    expect(state().savings['g1']?.status).toBe('saving')

    answer(0, saved('g1', 2))
    expect(loads).toHaveLength(3)
    expect(state().data?.nextGames.games[0].bet?.scoreTeamHome).toBe(2)
  })
})
