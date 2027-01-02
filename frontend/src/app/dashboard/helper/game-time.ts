import {differenceInCalendarDays, differenceInMinutes, format} from 'date-fns'
import {de} from 'date-fns/locale/de'

const MINUTES_PER_DAY = 24 * 60

export function formatDay(timestamp: Date, now: Date): string {
  const time = new Date(timestamp)
  switch (differenceInCalendarDays(time, now)) {
  case -1:
    return 'Gestern'
  case 0:
    return 'Heute'
  case 1:
    return 'Morgen'
  default:
    return format(time, 'EEEEEE dd.MM.', {locale: de})
  }
}

export function formatTime(timestamp: Date): string {
  return format(new Date(timestamp), 'HH:mm')
}

export function formatUntil(timestamp: Date, now: Date): string {
  const minutes = Math.max(0, differenceInMinutes(new Date(timestamp), now, {roundingMethod: 'ceil'}))
  if (minutes < 60) return `in ${String(minutes)} Min`
  if (minutes < 2 * MINUTES_PER_DAY) return `in ${String(Math.floor(minutes / 60))} Std`
  return `in ${String(Math.floor(minutes / MINUTES_PER_DAY))} Tagen`
}

export interface Countdown {
  days: number
  hours: number
  minutes: number
}

export function countdownTo(timestamp: Date, now: Date): Countdown {
  const minutes = Math.max(0, differenceInMinutes(new Date(timestamp), now))
  return {
    days: Math.floor(minutes / MINUTES_PER_DAY),
    hours: Math.floor(minutes % MINUTES_PER_DAY / 60),
    minutes: minutes % 60
  }
}
