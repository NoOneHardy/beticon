import {TestBed} from '@angular/core/testing'
import {provideRouter} from '@angular/router'
import {provideMockActions} from '@ngrx/effects/testing'
import {Action} from '@ngrx/store'
import {Observable, of, throwError} from 'rxjs'
import {SnackbarService} from '../../shared/services/snackbar/snackbar.service'
import {UserService} from '../user.service'
import {
  emailVerificationLinkSent,
  fetchNotificationPreferences,
  logout,
  markNotificationAsRead,
  resetUserLoading,
  sendEmailVerificationLink,
  updateNotificationPreferences
} from './user.actions'
import {UserEffects} from './user.effects'

describe('UserEffects', () => {
  function emittedWhenRequestFails(effect: 'logout' | 'markNotificationAsRead' | 'fetchNotificationPreferences' | 'updateNotificationPreferences' | 'sendEmailVerificationLink', action: Action): Action[] {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideMockActions(() => of(action)),
        {provide: UserService, useValue: {[effect]: () => throwError(() => null)}},
        {provide: SnackbarService, useValue: {}}
      ]
    })
    const emitted: Action[] = []

    const effect$: Observable<Action> = TestBed.inject(UserEffects)[effect]
    effect$.subscribe({
      next: result => emitted.push(result),
      error: () => undefined
    })

    return emitted
  }

  it('should finish loading when marking a withdrawn notification as read fails, so that its link still opens', () => {
    expect(emittedWhenRequestFails('markNotificationAsRead', markNotificationAsRead({id: 'withdrawn'}))).toEqual([resetUserLoading()])
  })

  it('should finish loading when the logout fails', () => {
    expect(emittedWhenRequestFails('logout', logout())).toEqual([resetUserLoading()])
  })

  it('should finish loading when fetching the notification preferences fails', () => {
    expect(emittedWhenRequestFails('fetchNotificationPreferences', fetchNotificationPreferences())).toEqual([resetUserLoading()])
  })

  it('should finish loading when saving the notification preferences fails', () => {
    expect(emittedWhenRequestFails('updateNotificationPreferences', updateNotificationPreferences({preferences: []}))).toEqual([resetUserLoading()])
  })

  it('should report an unsent verification link when the request fails', () => {
    expect(emittedWhenRequestFails('sendEmailVerificationLink', sendEmailVerificationLink())).toEqual([emailVerificationLinkSent({isSent: false})])
  })
})
