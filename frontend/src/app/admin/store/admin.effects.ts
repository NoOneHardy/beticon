import {inject, Injectable} from '@angular/core'
import {Actions, createEffect, ofType} from '@ngrx/effects'
import {AdminService} from '../admin.service'
import {applicationReviewed, confirmUser, denyUser, loadUsers, resetAdminLoading, usersLoaded} from './admin.actions'
import {catchError, exhaustMap, map, of} from 'rxjs'

// noinspection JSUnusedGlobalSymbols
@Injectable({
  providedIn: 'root'
})
export class AdminEffects {
  private actions$ = inject(Actions)
  private adminService = inject(AdminService)

  loadUsers = createEffect(() => this.actions$.pipe(
    ofType(loadUsers),
    exhaustMap(() => {
      return this.adminService.getUsers().pipe(
        map(users => usersLoaded({users})),
        catchError(() => of(resetAdminLoading()))
      )
    })
  ))

  confirmUser = createEffect(() => this.actions$.pipe(
    ofType(confirmUser),
    exhaustMap((action) => {
      return this.adminService.confirmUser(action.id).pipe(
        map(user => applicationReviewed({user})),
        catchError(() => of(resetAdminLoading()))
      )
    })
  ))

  denyUser = createEffect(() => this.actions$.pipe(
    ofType(denyUser),
    exhaustMap((action) => {
      return this.adminService.denyUser(action.id).pipe(
        map(user => applicationReviewed({user})),
        catchError(() => of(resetAdminLoading()))
      )
    })
  ))
}
