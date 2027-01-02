import {BetSaving} from '../../../model/dashboard/bet-saving'
import {Bet} from '../../../model/game/bet'
import {formatScoreline} from '../../helper/scoreline'

export interface Digits {
  home: string
  guest: string
}

export type RowState = 'open' | 'partial' | 'bet' | 'editing' | BetSaving['status']

export function onlyDigits(value: string): string {
  return value.replace(/\D/g, '').slice(0, 2)
}

export function toDigits(bet: Bet | null): Digits {
  return {home: String(bet?.scoreTeamHome ?? ''), guest: String(bet?.scoreTeamGuest ?? '')}
}

export function isComplete({home, guest}: Digits): boolean {
  return home !== '' && guest !== ''
}

export function isEmpty({home, guest}: Digits): boolean {
  return home === '' && guest === ''
}

export function isSameScoreline(digits: Digits, bet: Bet | null): boolean {
  if (!bet) return isEmpty(digits)
  return isComplete(digits) && Number(digits.home) === bet.scoreTeamHome && Number(digits.guest) === bet.scoreTeamGuest
}

export function rowState(digits: Digits, bet: Bet | null, saving: BetSaving | undefined): RowState {
  if (!isComplete(digits) && !isEmpty(digits)) return bet ? 'editing' : 'partial'

  const isGivenUp = saving?.status === 'failed' && isEmpty(digits) && !bet
  if (saving && !isGivenUp) return saving.status
  return bet ? 'bet' : 'open'
}

export function statusText(state: RowState, bet: Bet | null, saving: BetSaving | undefined): string {
  const texts: Record<RowState, string> = {
    open: 'offen',
    partial: 'unvollständig',
    bet: 'getippt',
    editing: `Änderung unvollständig, gespeichert bleibt ${formatScoreline(bet)}`,
    saving: 'speichert …',
    saved: 'gespeichert',
    removed: `Tipp entfernt${freedJoker(saving)}`,
    failed: 'nicht gespeichert',
    locked: 'Angepfiffen, Tipp gesperrt'
  }
  return texts[state]
}

export function announcement(
  status: BetSaving['status'] | undefined, game: string, bet: Bet | null, saving: BetSaving | undefined
): string | null {
  switch (status) {
  case 'saved':
    return `Tipp ${game} ${formatScoreline(bet)} gespeichert`
  case 'removed':
    return `Tipp ${game} entfernt${freedJoker(saving)}`
  case 'failed':
    return `Tipp ${game} konnte nicht gespeichert werden`
  case 'locked':
    return `${game} ist angepfiffen, Tipp nicht mehr möglich`
  default:
    return null
  }
}

function freedJoker(saving: BetSaving | undefined): string {
  const joker = saving?.removedBet?.joker ?? 1
  return joker > 1 ? `, Joker ×${String(joker)} wieder frei` : ''
}
