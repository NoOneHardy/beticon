import {TestBed} from '@angular/core/testing'
import {provideRouter} from '@angular/router'
import {provideMockActions} from '@ngrx/effects/testing'
import {Action} from '@ngrx/store'
import {of, throwError} from 'rxjs'
import {SnackbarService} from '../../shared/services/snackbar/snackbar.service'
import {UserService} from '../user.service'
import {markedNotificationAsRead, markNotificationAsRead} from './user.actions'
import {UserEffects} from './user.effects'

describe('UserEffects', () => {
  it('should finish loading when marking a withdrawn notification as read fails, so that its link still opens', () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideMockActions(() => of(markNotificationAsRead({id: 'withdrawn'}))),
        {provide: UserService, useValue: {markNotificationAsRead: () => throwError(() => null)}},
        {provide: SnackbarService, useValue: {}}
      ]
    })
    const emitted: Action[] = []

    TestBed.inject(UserEffects).markNotificationAsRead.subscribe({
      next: action => emitted.push(action),
      error: () => undefined
    })

    expect(emitted).toEqual([markedNotificationAsRead()])
  })
})
