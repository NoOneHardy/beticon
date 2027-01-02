import {signal} from '@angular/core'
import {LiveAnnouncer} from '@angular/cdk/a11y'
import {ComponentFixture, TestBed} from '@angular/core/testing'
import {provideRouter} from '@angular/router'
import {MockStore, provideMockStore} from '@ngrx/store/testing'
import {BetSaving} from '../model/dashboard/bet-saving'
import {DashboardData} from '../model/dashboard/dashboard-data'
import {BetForm} from '../model/game/bet-form'
import {BetGame} from '../model/game/bet-game'
import {mockBet, mockDashboard, mockEntry, mockGame, mockResult} from '../model/mock/dashboard.mock'
import {mockUser1} from '../model/mock/user.mock'
import {findElement} from '../shared/helper/test.helper'
import {ClockService} from '../shared/services/clock/clock.service'
import {ViewportService} from '../shared/services/viewport/viewport.service'
import {selectUser} from '../user-management/store/user.feature'
import {DashboardComponent} from './dashboard.component'
import {openDashboard, reloadDashboard, saveBet} from './store/dashboard.actions'
import {DashboardState, initialState} from './store/dashboard.feature'

const loadedState: DashboardState = {
  ...initialState, data: mockDashboard, loadedAt: new Date('2026-06-18T17:40:00')
}

const finished: Partial<DashboardData> = {
  phase: 'FINISHED',
  nextGames: {games: [], furtherOpenGames: 0},
  gamesInPlay: [],
  finished: {
    bestBet: {
      ...mockResult('final', 2, 1, mockBet('final', 2, 1, 3)),
      bet: {
        ...mockBet('final', 2, 1, 3),
        points: {correctWinner: 5, correctGoalsHome: 2, correctGoalsGuest: 2, correctGoalsTotal: 1, joker: 3, total: 30}
      }
    },
    betsPlaced: 101,
    games: 104
  },
  jackpot: {
    ...mockDashboard.jackpot,
    paidPlaces: mockDashboard.jackpot.paidPlaces.map((paid, i) => ({
      ...paid, winner: {username: ['Sandra', 'Lena', 'Tobi', 'Jonas', 'Max'][i], isMe: i === 1}
    }))
  }
}

const before: Partial<DashboardData> = {
  phase: 'BEFORE',
  gamesInPlay: [],
  latestResults: {points: 0, games: []},
  before: {firstKickoff: '2026-06-20T20:46:00' as unknown as Date, betsPlaced: 9, betsPossible: 72}
}

function spacedTextOf(node: Node | null): string {
  if (!node) return ''
  if (node.nodeType === Node.TEXT_NODE) return (node.textContent ?? '').replace(/\s+/g, ' ').trim()
  return Array.from(node.childNodes).map(spacedTextOf).filter(text => text !== '').join(' ').replace(/ ([.,])/g, '$1')
}

describe('DashboardComponent', () => {
  let fixture: ComponentFixture<DashboardComponent>
  let store: MockStore
  const now = signal(new Date())
  const isTwoZone = signal(false)
  const announce = vi.fn()

  beforeEach(() => {
    now.set(new Date('2026-06-18T17:46:00'))
    isTwoZone.set(false)
    announce.mockReset()
    TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideRouter([]),
        provideMockStore({selectors: [{selector: selectUser, value: {...mockUser1, username: 'Lena'}}]}),
        {provide: ClockService, useValue: {now}},
        {provide: ViewportService, useValue: {isTwoZone}},
        {provide: LiveAnnouncer, useValue: {announce}}
      ]
    })
    store = TestBed.inject<MockStore>(MockStore)
    vi.spyOn(store, 'dispatch')
  })

  function setState(state: Partial<DashboardState>): void {
    store.setState({dashboard: {...loadedState, ...state}})
    store.refreshState()
    if (fixture as unknown) fixture.detectChanges()
  }

  function render(data: Partial<DashboardData> = {}, state: Partial<DashboardState> = {}): void {
    store.setState({dashboard: {...loadedState, data: {...mockDashboard, ...data}, ...state}})
    fixture = TestBed.createComponent(DashboardComponent)
    document.body.appendChild(fixture.nativeElement as HTMLElement)
    fixture.detectChanges()
  }

  const element = () => fixture.nativeElement as HTMLElement
  const text = (selector?: string) => spacedTextOf(selector ? findElement(fixture, selector) : element())
  const greeting = () => text('h1')
  const headings = () => Array.from(element().querySelectorAll('h2')).map(heading => spacedTextOf(heading))

  function box(game: string, side: 'Heim' | 'Gast'): HTMLInputElement {
    const input = element().querySelector<HTMLInputElement>(`input[aria-label^="Tore ${side} ${game},"]`)
    if (!input) throw new Error(`No Scoreline box for ${side} ${game}`)
    return input
  }

  const row = (game: string) => box(game, 'Heim').closest('[role="group"]')
  const rowText = (game: string) => spacedTextOf(row(game))
  const shownGames = () => Array.from(element().querySelectorAll('input[aria-label^="Tore Heim"]'))
    .map(input => /Heim (\w+),/.exec(input.getAttribute('aria-label') ?? '')?.[1])

  function type(game: string, side: 'Heim' | 'Gast', value: string): void {
    const input = box(game, side)
    input.value = value
    input.dispatchEvent(new Event('input'))
    fixture.detectChanges()
  }

  function click(label: string, parent: Element = element()): void {
    const button = Array.from(parent.querySelectorAll('button')).find(({textContent}) => textContent.includes(label))
    if (!button) throw new Error(`No button '${label}'`)
    button.click()
    fixture.detectChanges()
  }

  const dispatchedSaves = () => vi.mocked(store.dispatch).mock.calls
    .map(([action]) => action as unknown as { type: string, bet?: BetForm })
    .filter(({type}) => type === saveBet.type)
    .map(({bet}) => bet)

  const saving = (status: BetSaving['status'], removedBet: BetSaving['removedBet'] = null) =>
    ({status, pendingRequests: status === 'saving' ? 1 : 0, removedBet})

  const gamesWith = (changed: BetGame) => ({
    ...mockDashboard.nextGames,
    games: mockDashboard.nextGames.games.map(game => game.id === changed.id ? changed : game)
  })

  afterEach(() => {
    element().remove()
  })

  describe('loading', () => {
    it('should open the dashboard and show placeholders while it loads', () => {
      render({}, {data: null, isLoading: true})
      expect(store.dispatch).toHaveBeenCalledExactlyOnceWith(openDashboard())
      expect(text('[role="status"]')).toBe('Dashboard wird geladen')
    })

    it('should offer to load again when the dashboard could not be loaded', () => {
      render({}, {data: null, hasLoadFailed: true})
      expect(text('[role="alert"]')).toContain('Das Dashboard konnte nicht geladen werden')
      click('Erneut laden')
      expect(store.dispatch).toHaveBeenLastCalledWith(reloadDashboard())
    })

    it('should keep the old data with its time when a reload fails', () => {
      render({}, {hasLoadFailed: true})
      expect(text()).toContain('Stand von 17:40 Uhr')
      expect(headings()).toContain('Letzte Resultate')
      click('Erneut versuchen')
      expect(store.dispatch).toHaveBeenLastCalledWith(reloadDashboard())
    })

    it('should move the focus to the greeting after a successful retry', async () => {
      render({}, {hasLoadFailed: true})
      click('Erneut versuchen')
      setState({loadedAt: new Date('2026-06-18T17:46:00')})
      await fixture.whenStable()
      expect(document.activeElement).toBe(element().querySelector('h1'))
      expect(announce).toHaveBeenCalledWith('Dashboard aktualisiert')
    })

    it('should reload when the page becomes visible again', () => {
      render()
      document.dispatchEvent(new Event('visibilitychange'))
      expect(store.dispatch).toHaveBeenLastCalledWith(reloadDashboard())
    })
  })

  describe('tournament phases', () => {
    it('should show games, standing, results and statistics while the tournament is running', () => {
      render()
      expect(headings()).toEqual(['Läuft', '3 offene Tipps', 'Dein Stand', 'Letzte Resultate', 'Statistik'])
      expect(text()).toContain('Jackpot CHF 240 · 24 Teilnehmer')
      expect(text()).toContain('3 Punkte bis Rang 6')
    })

    it('should show the countdown, the placed Bets and the payouts before the tournament', () => {
      render(before)
      expect(headings()).toEqual(['Noch', '3 offene Tipps', 'Jackpot'])
      expect(text()).toContain('2 Tage 3 Std 0 Min')
      expect(text()).toContain('9 von 72 Tipps erfasst')
      expect(text()).toContain('40 % CHF 96')
      expect(text()).toContain('5 % CHF 12.50')
      expect(greeting()).toBe('Hallo Lena, das erste Spiel beginnt in 2 Tagen.')
    })

    it('should leave out the countdown while no game is set', () => {
      render({...before, before: {firstKickoff: null, betsPlaced: 0, betsPossible: 0}, nextGames: {games: [], furtherOpenGames: 0}})
      expect(headings()).not.toContain('Noch')
      expect(greeting()).toBe('Hallo Lena, die ersten Spiele sind noch nicht bekannt.')
    })

    it('should show the final Ranking, the winners and the own numbers after the tournament', () => {
      render(finished)
      expect(headings()).toEqual(['Dein Schlussrang', 'Gewinner', 'Dein Turnier in Zahlen'])
      expect(text()).toContain('Dein Gewinn CHF 60')
      expect(text()).toContain('Lena Du')
      expect(text()).toContain('30 Punkte')
      expect(text()).toContain('Heim final 2:1 Gast final, Joker ×3')
      expect(text()).toContain('101 von 104')
      expect(element().querySelector('input')).toBeNull()
      expect(greeting()).toBe('Hallo Lena, das Turnier ist beendet.')
    })

    it('should show the standing once, whatever the width', () => {
      render()
      isTwoZone.set(true)
      fixture.detectChanges()
      expect(headings().filter(heading => heading === 'Dein Stand')).toHaveLength(1)
      expect(text('aside')).toContain('Dein Stand')
    })
  })

  describe('standing', () => {
    const shownNames = () => Array.from(element().querySelectorAll('.entry .name'))
      .map(name => spacedTextOf(name).replace(' Du', ''))

    it('should show the top three and the neighbours on the phone, and all ten places in two zones', () => {
      render()
      expect(shownNames()).toEqual(['Tobi', 'Sandra', 'Max', 'Fabienne', 'Lena', 'Chrigu'])

      isTwoZone.set(true)
      fixture.detectChanges()
      expect(shownNames()).toHaveLength(10)
    })

    it('should say that the Leaderboard starts with the first Result', () => {
      render({latestResults: {points: 0, games: []}})
      expect(text()).toContain('Die Rangliste startet mit dem ersten Resultat.')
      expect(shownNames()).toEqual([])
      expect(headings()).not.toContain('Letzte Resultate')
      expect(headings()).not.toContain('Statistik')
    })

    it('should show the leader without a gap', () => {
      render({standing: {...mockDashboard.standing, ranking: 1, movement: -1, gap: null}})
      expect(text()).toContain('Du führst die Rangliste an.')
      expect(text()).toContain('1 Platz verloren')
    })
  })

  describe('application', () => {
    const standing = {...mockDashboard.standing, isRanked: false, gap: null, ranking: 8}
    const leaderboard = [mockEntry(1, 'Tobi', 163), mockEntry(2, 'Sandra', 158)]

    it('should not mention an approved Application', () => {
      render()
      expect(text()).not.toContain('Teilnahme')
    })

    it('should show a pending player how to pay and the Ranking their Points would give', () => {
      render({
        application: {status: 'PENDING', payment: {fee: 10, twintNumber: '079 000 00 00'}}, standing, leaderboard
      })
      expect(headings()).toContain('Deine Teilnahme ist noch nicht bestätigt')
      expect(text()).toContain('CHF 10.00 via TWINT an 079 000 00 00 senden')
      expect(text()).toContain('«Lena»')
      expect(text()).toContain('Mit deinen 134 Punkten wärst du auf Rang 8.')
      expect(headings()).toContain('Rangliste')
      expect(box('g1', 'Heim').disabled).toBe(false)
    })

    it('should tell a denied player to contact the Host, without a would-be Ranking', () => {
      render({application: {status: 'DENIED', payment: null}, standing, leaderboard})
      expect(headings()).toContain('Deine Teilnahme wurde abgelehnt')
      expect(text()).toContain('Wende dich an den Host')
      expect(text()).not.toContain('wärst du')
    })
  })

  describe('host', () => {
    it('should link the duties to their admin pages', () => {
      render({host: {openApplications: 2, gamesWithoutResult: 1}})
      const links = Array.from(element().querySelectorAll('nav a'))
        .map(link => [link.getAttribute('href'), spacedTextOf(link)])
      expect(links).toEqual([
        ['/admin/users', 'person_add 2 Anträge offen'], ['/admin/results', 'scoreboard 1 Spiel ohne Resultat']
      ])
    })

    it('should show no strip without duties or to other players', () => {
      render({host: {openApplications: 0, gamesWithoutResult: 0}})
      expect(element().querySelector('nav')).toBeNull()
    })
  })

  describe('next games', () => {
    it('should count the Open Games, mark the next one and name the further ones', () => {
      render()
      expect(shownGames()).toEqual(['g1', 'g2', 'g3', 'g4', 'g5'])
      expect(greeting()).toBe('Hallo Lena, dein nächster offener Tipp schliesst heute um 18:00 (in 14 Min).')
      expect(rowText('g1')).toContain('offen')
      expect(row('g1')?.classList).toContain('-lead')
      expect(rowText('g3')).toContain('getippt')
      expect(rowText('g5')).toContain('×2')
      expect(text()).toContain('7 weitere offene Spiele im Tippschein')
      expect(box('g3', 'Heim').value).toBe('2')
    })

    it('should follow a saved Bet with the count, the greeting and the marker', () => {
      render()
      setState({
        data: {...mockDashboard, nextGames: gamesWith(mockGame('g1', '2026-06-18T18:00:00', mockBet('g1', 1, 0)))},
        savings: {g1: saving('saved')}
      })
      expect(rowText('g1')).toContain('gespeichert')
      expect(headings()).toContain('2 offene Tipps')
      expect(greeting()).toContain('heute um 21:00')
      expect(row('g2')?.classList).toContain('-lead')
      expect(announce).toHaveBeenCalledWith('Tipp Heim g1 gegen Gast g1 1:0 gespeichert')
    })

    it('should say when all shown games are bet, and how many further ones are open', () => {
      const games = mockDashboard.nextGames.games.map(game => ({...game, bet: mockBet(game.id, 1, 0)}))
      render({nextGames: {games, furtherOpenGames: 7}})
      expect(text('bet-next-games h2')).toContain('Nächste Spiele getippt')
      expect(greeting()).toBe('Hallo Lena, die nächsten Spiele sind getippt, 7 weitere offen.')

      setState({data: {...mockDashboard, nextGames: {games, furtherOpenGames: 0}}})
      expect(greeting()).toBe('Hallo Lena, alles getippt. Nächstes Spiel heute um 18:00.')
      expect(text()).not.toContain('im Tippschein')
    })

    it('should say in a gap that the next games are not known yet', () => {
      render({nextGames: {games: [], furtherOpenGames: 0}, gamesInPlay: []})
      expect(text()).toContain('Nächste Spiele noch nicht bekannt.')
      expect(greeting()).toBe('Hallo Lena, die nächsten Spiele sind noch nicht bekannt.')
      expect(headings()).not.toContain('Läuft')
    })
  })

  describe('entering a Scoreline', () => {
    it('should save once both boxes are filled, and not before', () => {
      render()
      type('g1', 'Heim', '2')
      expect(rowText('g1')).toContain('unvollständig')
      expect(headings()).toContain('3 offene Tipps')
      expect(dispatchedSaves()).toEqual([])

      type('g1', 'Gast', '1')
      expect(dispatchedSaves()).toEqual([{game: 'g1', scoreTeamHome: 2, scoreTeamGuest: 1, joker: 1}])

      setState({savings: {g1: saving('saving')}})
      expect(rowText('g1')).toContain('speichert …')
      expect(headings()).toContain('2 offene Tipps')
    })

    it('should accept only digits, at most two', () => {
      render()
      type('g1', 'Heim', '-1a23')
      expect(box('g1', 'Heim').value).toBe('12')
    })

    it('should keep the saved Bet while one box is empty, and its Joker when it changes', () => {
      render()
      type('g5', 'Heim', '')
      expect(dispatchedSaves()).toEqual([])
      expect(rowText('g5')).toContain('Änderung unvollständig, gespeichert bleibt 3:0')
      expect(rowText('g5')).toContain('×2')

      type('g5', 'Heim', '4')
      expect(dispatchedSaves()).toEqual([{game: 'g5', scoreTeamHome: 4, scoreTeamGuest: 0, joker: 2}])
    })

    it('should remove a Bet when both boxes are emptied, and restore it with its Joker', () => {
      render()
      type('g5', 'Heim', '')
      type('g5', 'Gast', '')
      expect(dispatchedSaves()).toEqual([{game: 'g5', scoreTeamHome: null, scoreTeamGuest: null, joker: 1}])

      const removed = {...mockDashboard, nextGames: gamesWith(mockGame('g5', '2026-06-20T21:00:00'))}
      setState({savings: {g5: saving('saving')}})
      setState({data: removed, savings: {g5: saving('removed', mockBet('g5', 3, 0, 2))}})
      expect(rowText('g5')).toContain('Tipp entfernt, Joker ×2 wieder frei')
      expect(headings()).toContain('4 offene Tipps')
      expect(announce).toHaveBeenCalledWith('Tipp Heim g5 gegen Gast g5 entfernt, Joker ×2 wieder frei')

      click('Rückgängig')
      expect(dispatchedSaves()[1]).toEqual({game: 'g5', scoreTeamHome: 3, scoreTeamGuest: 0, joker: 2})
      expect(document.activeElement).toBe(box('g5', 'Heim'))
      setState({data: removed, savings: {g5: saving('saving')}})
      setState({savings: {g5: saving('saved')}})
      expect(announce).toHaveBeenLastCalledWith('Tipp wiederhergestellt')
    })

    it('should keep the Joker of a removed Bet when its restoring fails and is tried again', () => {
      const removed = {...mockDashboard, nextGames: gamesWith(mockGame('g5', '2026-06-20T21:00:00'))}
      render(removed, {savings: {g5: saving('removed', mockBet('g5', 3, 0, 2))}})
      click('Rückgängig')
      setState({data: removed, savings: {g5: saving('failed')}})
      click('Erneut versuchen', row('g5') ?? undefined)
      expect(dispatchedSaves()[1]).toEqual({game: 'g5', scoreTeamHome: 3, scoreTeamGuest: 0, joker: 2})

      type('g5', 'Heim', '')
      type('g5', 'Gast', '')
      type('g5', 'Heim', '1')
      type('g5', 'Gast', '1')
      expect(dispatchedSaves().at(-1)).toEqual({game: 'g5', scoreTeamHome: 1, scoreTeamGuest: 1, joker: 1})
    })

    it('should keep the digits of a failed save and try again', () => {
      render()
      type('g1', 'Heim', '2')
      type('g1', 'Gast', '1')
      setState({savings: {g1: saving('saving')}})
      setState({savings: {g1: saving('failed')}})
      expect(rowText('g1')).toContain('nicht gespeichert')
      expect(box('g1', 'Heim').value).toBe('2')
      expect(headings()).toContain('3 offene Tipps')
      expect(announce).toHaveBeenCalledWith('Tipp Heim g1 gegen Gast g1 konnte nicht gespeichert werden')

      click('Erneut versuchen', row('g1') ?? undefined)
      expect(dispatchedSaves()[1]).toEqual({game: 'g1', scoreTeamHome: 2, scoreTeamGuest: 1, joker: 1})
    })

    it('should keep unsaved digits over a reload', () => {
      render()
      type('g2', 'Heim', '1')
      setState({loadedAt: new Date('2026-06-18T17:46:00'), data: {...mockDashboard, nextGames: gamesWith(mockGame('g2', '2026-06-18T21:00:00'))}})
      expect(box('g2', 'Heim').value).toBe('1')
    })
  })

  describe('kick-off', () => {
    const kickOffFirstGame = () => {
      now.set(new Date('2026-06-18T18:00:00'))
      fixture.detectChanges()
    }
    const inPlay = () => Array.from(element().querySelectorAll('bet-games-in-play li')).map(game => spacedTextOf(game))

    it('should move a game to the games in play and load its successor', () => {
      render()
      expect(inPlay()).toHaveLength(1)
      expect(inPlay()[0]).toContain('Dein Tipp 2:0')

      kickOffFirstGame()
      expect(shownGames()).toEqual(['g2', 'g3', 'g4', 'g5'])
      expect(inPlay()[1]).toContain('Heim g1')
      expect(inPlay()[1]).toContain('Kein Tipp')
      expect(greeting()).toContain('heute um 21:00')
      expect(store.dispatch).toHaveBeenLastCalledWith(reloadDashboard())
    })

    it.each([
      {reason: 'focus', work: () => box('g1', 'Heim').focus()},
      {reason: 'an unsaved digit', work: () => type('g1', 'Gast', '1')}
    ])('should lock a row with $reason in place, for the rest of the visit', ({work}) => {
      render()
      work()
      fixture.detectChanges()
      kickOffFirstGame()
      box('g1', 'Heim').blur()
      fixture.detectChanges()

      expect(shownGames()).toEqual(['g1', 'g2', 'g3', 'g4', 'g5'])
      expect(rowText('g1')).toContain('Angepfiffen, Tipp gesperrt')
      expect(box('g1', 'Heim').disabled).toBe(true)
      expect(headings()).toContain('2 offene Tipps')
      expect(announce).toHaveBeenCalledWith('Heim g1 gegen Gast g1 ist angepfiffen, Tipp nicht mehr möglich')
      expect(store.dispatch).not.toHaveBeenCalledWith(reloadDashboard())
    })

    it('should load successors again once a row with unsaved digits is gone', () => {
      render()
      type('g1', 'Gast', '1')
      kickOffFirstGame()
      const games = mockDashboard.nextGames.games.slice(1)
      setState({loadedAt: new Date('2026-06-18T18:01:00'), data: {...mockDashboard, nextGames: {games, furtherOpenGames: 7}}})
      expect(store.dispatch).not.toHaveBeenCalledWith(reloadDashboard())

      now.set(new Date('2026-06-18T21:00:00'))
      fixture.detectChanges()
      expect(shownGames()).toEqual(['g3', 'g4', 'g5'])
      expect(store.dispatch).toHaveBeenLastCalledWith(reloadDashboard())
    })

    it('should lock a row whose Bet the service rejected because of the kick-off', () => {
      render()
      setState({savings: {g1: saving('locked')}})
      expect(rowText('g1')).toContain('Angepfiffen, Tipp gesperrt')
      kickOffFirstGame()
      expect(shownGames()).toContain('g1')
    })
  })

  describe('jokers', () => {
    it('should link the Remaining Jokers to the Tippschein and warn when they may be left over', () => {
      render()
      expect(text('a.jokers')).toContain('Joker übrig 2 ×2 1 ×3')
      expect(findElement(fixture, 'a.jokers')?.getAttribute('href')).toBe('/bets')
      expect(text()).not.toContain('Gruppenspiele für')

      setState({data: {...mockDashboard, jokers: {...mockDashboard.jokers, groupStageGamesOpenForBetting: 8, isRunningOut: true}}})
      expect(text('a.jokers')).toContain('Nur noch 8 Gruppenspiele für deine 3 Joker')
    })
  })

  describe('latest results', () => {
    const results = () => Array.from(element().querySelectorAll('bet-latest-results li'))
    const noPoints = (joker: 1 | 3) => ({
      correctWinner: null, correctGoalsHome: null, correctGoalsGuest: null, correctGoalsTotal: null, joker, total: 0
    })

    it('should read the Bet, the Result and the Points as text, with their sum in the heading', () => {
      render()
      expect(text('bet-latest-results')).toContain('+20 Punkte')
      expect(spacedTextOf(results()[0])).toContain('Dein Tipp 2:1, Resultat 2:1, 20 Punkte.')
      expect(results()[0].querySelectorAll('.strip .-on')).toHaveLength(4)
    })

    it('should mark a missing Bet, a Wasted Joker and a modified Result', () => {
      render({
        latestResults: {
          points: 0,
          games: [
            {...mockResult('r1', 1, 1), isModified: true},
            mockResult('r2', 0, 1, {...mockBet('r2', 2, 0, 3), points: noPoints(3)})
          ]
        }
      })
      expect(spacedTextOf(results()[0])).toContain('Kein Tipp, Resultat 1:1, 0 Punkte.')
      expect(spacedTextOf(results()[0])).toContain('Resultat angepasst')
      expect(spacedTextOf(results()[1])).toContain('×3 verschenkt')
    })

    it('should open the Points breakdown on the phone and always show it in two zones', () => {
      render()
      expect(results()[0].querySelector('dl')).toBeNull()
      click('Punkteverteilung')
      expect(spacedTextOf(results()[0].querySelector('dl'))).toContain('Heimtore 2 / 2')

      isTwoZone.set(true)
      fixture.detectChanges()
      expect(text()).not.toContain('Punkteverteilung')
      expect(results()[0].querySelector('dl')).not.toBeNull()
    })
  })

  it('should show each statistic with the average of all players', () => {
    render()
    expect(text('bet-statistics')).toContain('Punkte pro Tipp 3.9 Ø 3.4')
    expect(text('bet-statistics')).toContain('Tendenz richtig 58 % Ø 58 %')
  })
})
