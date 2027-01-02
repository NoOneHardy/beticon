import {Injectable} from '@angular/core'
import {Observable} from 'rxjs'
import {DashboardData} from '../model/dashboard/dashboard-data'
import {BetForm} from '../model/game/bet-form'
import {BetGame} from '../model/game/bet-game'
import {BaseHttpService} from '../shared/services/base-http/base-http.service'

@Injectable({
  providedIn: 'root'
})
export class DashboardService extends BaseHttpService {
  loadDashboardData(): Observable<DashboardData> {
    return this.get<DashboardData>('/api/dashboard')
  }

  saveBet(bet: BetForm): Observable<BetGame> {
    return this.put<BetGame>(`/api/game/${bet.game}/bet`, bet)
  }
}
