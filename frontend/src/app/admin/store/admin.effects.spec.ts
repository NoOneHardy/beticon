import {TestBed} from '@angular/core/testing'
import {provideRouter} from '@angular/router'
import {provideMockActions} from '@ngrx/effects/testing'
import {Action} from '@ngrx/store'
import {Observable, of, throwError} from 'rxjs'
import {AdminService} from '../admin.service'
import {confirmUser, denyUser, loadUsers, resetAdminLoading} from './admin.actions'
import {AdminEffects} from './admin.effects'

describe('AdminEffects', () => {
  it.each([
    {effect: 'loadUsers', action: loadUsers()},
    {effect: 'confirmUser', action: confirmUser({id: 'user-1'})},
    {effect: 'denyUser', action: denyUser({id: 'user-1'})}
  ] as const)('should finish loading when $effect fails', ({effect, action}) => {
    const failingRequest = () => throwError(() => null)
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideMockActions(() => of(action)),
        {provide: AdminService, useValue: {getUsers: failingRequest, confirmUser: failingRequest, denyUser: failingRequest}}
      ]
    })
    const emitted: Action[] = []

    const effect$: Observable<Action> = TestBed.inject(AdminEffects)[effect]
    effect$.subscribe({
      next: result => emitted.push(result),
      error: () => undefined
    })

    expect(emitted).toEqual([resetAdminLoading()])
  })
})
