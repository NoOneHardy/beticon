export function formatScoreline(goals: { scoreTeamHome: number, scoreTeamGuest: number } | null): string {
  return goals ? `${String(goals.scoreTeamHome)}:${String(goals.scoreTeamGuest)}` : ''
}
