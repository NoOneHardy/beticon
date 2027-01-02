export interface Application {
  status: 'APPROVED' | 'PENDING' | 'DENIED'
  payment: Payment | null
}

export interface Payment {
  fee: number
  twintNumber: string
}
