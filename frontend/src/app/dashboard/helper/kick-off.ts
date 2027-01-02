export interface KickOffSituation {
  loadedAt: Date | null
  startedIds: string[]
  busyIds: ReadonlySet<string>
}

export interface KickOffs {
  loadedAt: Date | null
  lockedIds: ReadonlySet<string>
  movedIds: ReadonlySet<string>
}

// What happened to a Game at its kick-off stands until the next load, even when its row loses the focus.
export function decideKickOffs({loadedAt, startedIds, busyIds}: KickOffSituation, previous?: KickOffs): KickOffs {
  const decided = previous?.loadedAt === loadedAt ? previous : undefined
  const lockedIds = new Set(decided?.lockedIds)
  const movedIds = new Set(decided?.movedIds)

  for (const id of startedIds) {
    if (lockedIds.has(id) || movedIds.has(id)) continue
    if (busyIds.has(id)) lockedIds.add(id)
    else movedIds.add(id)
  }
  return {loadedAt, lockedIds, movedIds}
}
