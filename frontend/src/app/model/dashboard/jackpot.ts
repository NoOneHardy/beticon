export interface Jackpot {
  amount: number
  players: number
  fee: number
  paidPlaces: PaidPlace[]
}

export interface PaidPlace {
  place: number
  share: number
  amount: number
  winner: { username: string, isMe: boolean } | null
}
