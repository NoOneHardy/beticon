import {LiveAnnouncer} from '@angular/cdk/a11y'
import {DOCUMENT, NgTemplateOutlet} from '@angular/common'
import {afterRenderEffect, Component, computed, effect, ElementRef, inject, linkedSignal, OnInit, signal, viewChild} from '@angular/core'
import {Store} from '@ngrx/store'
import {BetGame} from '../model/game/bet-game'
import {ClockService} from '../shared/services/clock/clock.service'
import {ViewportService} from '../shared/services/viewport/viewport.service'
import {selectUser} from '../user-management/store/user.feature'
import {ApplicationNoticeComponent} from './components/application-notice/application-notice.component'
import {CountdownComponent} from './components/countdown/countdown.component'
import {DashboardSkeletonComponent} from './components/dashboard-skeleton/dashboard-skeleton.component'
import {FinalRankingComponent} from './components/final-ranking/final-ranking.component'
import {GamesInPlayComponent} from './components/games-in-play/games-in-play.component'
import {HostStripComponent} from './components/host-strip/host-strip.component'
import {JackpotComponent} from './components/jackpot/jackpot.component'
import {JokerDisplayComponent} from './components/joker-display/joker-display.component'
import {LatestResultsComponent} from './components/latest-results/latest-results.component'
import {NextGamesComponent} from './components/next-games/next-games.component'
import {StandingComponent} from './components/standing/standing.component'
import {StatisticsComponent} from './components/statistics/statistics.component'
import {TournamentNumbersComponent} from './components/tournament-numbers/tournament-numbers.component'
import {formatTime} from './helper/game-time'
import {mostImportantNews} from './helper/greeting'
import {decideKickOffs, KickOffs, KickOffSituation} from './helper/kick-off'
import {FrancsPipe} from './pipes/francs.pipe'
import {openDashboard, reloadDashboard} from './store/dashboard.actions'
import {selectData, selectHasLoadFailed, selectIsLoading, selectLoadedAt, selectSavings} from './store/dashboard.feature'

@Component({
  selector: 'bet-dashboard',
  imports: [
    ApplicationNoticeComponent,
    CountdownComponent,
    DashboardSkeletonComponent,
    FinalRankingComponent,
    FrancsPipe,
    GamesInPlayComponent,
    HostStripComponent,
    JackpotComponent,
    JokerDisplayComponent,
    LatestResultsComponent,
    NextGamesComponent,
    NgTemplateOutlet,
    StandingComponent,
    StatisticsComponent,
    TournamentNumbersComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
  host: {
    'class': 'beticon-design',
    '(document:visibilitychange)': 'onVisibilityChange()'
  }
})
export class DashboardComponent implements OnInit {
  private store = inject(Store)
  private document = inject(DOCUMENT)
  private announcer = inject(LiveAnnouncer)

  readonly now = inject(ClockService).now
  readonly isTwoZone = inject(ViewportService).isTwoZone

  private user = this.store.selectSignal(selectUser)
  readonly data = this.store.selectSignal(selectData)
  readonly isLoading = this.store.selectSignal(selectIsLoading)
  readonly hasLoadFailed = this.store.selectSignal(selectHasLoadFailed)
  readonly savings = this.store.selectSignal(selectSavings)
  private loadedAt = this.store.selectSignal(selectLoadedAt)

  private readonly greetingElement = viewChild<ElementRef<HTMLElement>>('greetingElement')
  private readonly retriedAfter = signal<Date | null | undefined>(undefined)

  private readonly rejectedIds = computed(() =>
    this.loadedNextGames().filter(({id}) => this.savings()[id]?.status === 'locked').map(({id}) => id)
  )
  private readonly reportedBusyIds = signal<ReadonlySet<string>>(new Set())
  private readonly busyIds = computed(() =>
    this.loadedNextGames().map(({id}) => id).filter(id => this.reportedBusyIds().has(id))
  )
  private readonly kickOffs = linkedSignal<KickOffSituation, KickOffs>({
    source: () => ({
      loadedAt: this.loadedAt(),
      startedIds: this.loadedNextGames().filter(game => new Date(game.timestamp) <= this.now()).map(({id}) => id),
      busyIds: new Set([...this.busyIds(), ...this.rejectedIds()])
    }),
    computation: (situation, previous) => decideKickOffs(situation, previous?.value)
  })
  private readonly reloadedForIds = signal<ReadonlySet<string>>(new Set())

  private readonly loadedNextGames = computed<BetGame[]>(() => this.data()?.nextGames.games ?? [])
  readonly lockedIds = computed<ReadonlySet<string>>(() =>
    new Set([...this.kickOffs().lockedIds, ...this.rejectedIds()])
  )
  readonly nextGames = computed(() => this.loadedNextGames().filter(({id}) => !this.kickOffs().movedIds.has(id)))
  readonly gamesInPlay = computed(() => [
    ...this.data()?.gamesInPlay ?? [],
    ...this.loadedNextGames().filter(({id}) => this.kickOffs().movedIds.has(id))
  ])
  readonly openGames = computed(() => this.nextGames().filter(({id, bet}) =>
    !bet && !this.lockedIds().has(id) && this.savings()[id]?.status !== 'saving'
  ))

  readonly username = computed(() => this.user()?.username ?? '')
  readonly greeting = computed(() => {
    const data = this.data()
    if (!data) return ''
    const news = mostImportantNews({
      data, nextGames: this.nextGames(), nextOpenGame: this.openGames().at(0), now: this.now()
    })
    return `Hallo ${this.username()}, ${news}`
  })
  readonly hasResults = computed(() => (this.data()?.latestResults.games.length ?? 0) > 0)
  readonly hostDuties = computed(() => {
    const host = this.data()?.host
    return host && host.openApplications + host.gamesWithoutResult > 0 ? host : null
  })
  readonly loadedTime = computed(() => {
    const loadedAt = this.loadedAt()
    return loadedAt ? formatTime(loadedAt) : ''
  })

  constructor() {
    effect(() => this.loadSuccessorsOfMovedGames())
    afterRenderEffect(() => this.returnToGreetingAfterRetry())
  }

  ngOnInit(): void {
    this.store.dispatch(openDashboard())
  }

  onVisibilityChange(): void {
    if (this.document.visibilityState === 'visible') this.store.dispatch(reloadDashboard())
  }

  onBusyChange({gameId, isBusy}: { gameId: string, isBusy: boolean }): void {
    this.reportedBusyIds.update(ids => {
      const others = [...ids].filter(id => id !== gameId)
      return new Set(isBusy ? [...others, gameId] : others)
    })
  }

  retry(): void {
    this.retriedAfter.set(this.loadedAt())
    this.store.dispatch(reloadDashboard())
  }

  private loadSuccessorsOfMovedGames(): void {
    const isUndisturbed = this.busyIds().length === 0 && this.lockedIds().size === 0
    const newlyMoved = [...this.kickOffs().movedIds].filter(id => !this.reloadedForIds().has(id))
    if (!isUndisturbed || newlyMoved.length === 0) return

    this.reloadedForIds.update(ids => new Set([...ids, ...newlyMoved]))
    this.store.dispatch(reloadDashboard())
  }

  private returnToGreetingAfterRetry(): void {
    const retriedAfter = this.retriedAfter()
    const greeting = this.greetingElement()
    if (retriedAfter === undefined || retriedAfter === this.loadedAt() || !greeting) return

    this.retriedAfter.set(undefined)
    greeting.nativeElement.focus()
    void this.announcer.announce('Dashboard aktualisiert')
  }
}
