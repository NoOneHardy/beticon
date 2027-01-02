import {DashboardData} from '../../model/dashboard/dashboard-data'
import {BetGame} from '../../model/game/bet-game'
import {formatDay, formatTime, formatUntil} from './game-time'

export interface GreetingContext {
  data: DashboardData
  nextGames: BetGame[]
  nextOpenGame: BetGame | undefined
  now: Date
}

export function mostImportantNews({data, nextGames, nextOpenGame, now}: GreetingContext): string {
  if (data.phase === 'FINISHED') return 'das Turnier ist beendet.'
  if (data.phase === 'BEFORE') {
    const kickoff = data.before?.firstKickoff
    return kickoff
      ? `das erste Spiel beginnt ${formatUntil(kickoff, now)}.`
      : 'die ersten Spiele sind noch nicht bekannt.'
  }
  if (nextOpenGame) return `dein nächster offener Tipp schliesst ${deadline(nextOpenGame, now)}.`
  if (nextGames.length === 0) return 'die nächsten Spiele sind noch nicht bekannt.'

  const further = data.nextGames.furtherOpenGames
  if (further > 0) return `die nächsten Spiele sind getippt, ${String(further)} weitere offen.`
  return `alles getippt. Nächstes Spiel ${dayAndTime(nextGames[0], now)}.`
}

function deadline(game: BetGame, now: Date): string {
  const isToday = formatDay(game.timestamp, now) === 'Heute'
  return dayAndTime(game, now) + (isToday ? ` (${formatUntil(game.timestamp, now)})` : '')
}

function dayAndTime({timestamp}: BetGame, now: Date): string {
  const day = formatDay(timestamp, now)
  const isRelative = day === 'Heute' || day === 'Morgen'
  return `${isRelative ? day.toLowerCase() : day} um ${formatTime(timestamp)}`
}
