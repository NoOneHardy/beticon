import {inject, Injectable} from '@angular/core'
import {Actions, createEffect, ofType} from '@ngrx/effects'
import {UserService} from '../user.service'
import {
  avatarUploaded,
  createUser, createUserFailed,
  emailVerificationLinkSent,
  emailVerified,
  fetchNotificationPreferences,
  fetchUserInfo,
  loggedOut,
  logout,
  markedNotificationAsRead,
  markNotificationAsRead,
  notificationPreferencesFetched,
  notificationPreferencesUpdated,
  passwordResetDone,
  passwordResetLinkRequested,
  rejectLogin,
  requestPasswordResetLink,
  resetPassword,
  resetUserLoading,
  sendEmailVerificationLink,
  updateNotificationPreferences,
  updateUser,
  uploadAvatar,
  userCreated,
  userInfoFetched,
  userLoggedIn,
  userLogin,
  userUpdated,
  verifyEmail
} from './user.actions'
import {catchError, exhaustMap, map, of, tap} from 'rxjs'
import {Router} from '@angular/router'
import {SnackbarService} from '../../shared/services/snackbar/snackbar.service'
import {noAction} from '../../shared/store/global.actions'
import {ServiceError} from '../../model/error'

// noinspection JSUnusedGlobalSymbols
@Injectable({
  providedIn: 'root'
})
export class UserEffects {
  private actions$ = inject(Actions)
  private userService = inject(UserService)
  private snackbarService = inject(SnackbarService)
  private router = inject(Router)

  signup = createEffect(() => this.actions$.pipe(
    ofType(createUser),
    exhaustMap(action => {
      return this.userService.createUser(action.user).pipe(
        map(() => userCreated({
          username: action.user.username,
          password: action.user.password
        })),
        catchError(() => of(createUserFailed()))
      )
    })
  ))

  userCreated = createEffect(() => this.actions$.pipe(
    ofType(userCreated),
    tap(() => {
      this.snackbarService.addMessage({
        message: 'Benutzer erfolgreich erstellt',
      })
    }),
    map((data) => userLogin(data))
  ))

  login = createEffect(() => this.actions$.pipe(
    ofType(userLogin),
    exhaustMap(action => {
      return this.userService.login(action).pipe(
        map((res) => {
          return userLoggedIn(res)
        }),
        catchError(() => {
          return of(rejectLogin())
        })
      )
    })
  ))

  loggedIn = createEffect(() => this.actions$.pipe(
    ofType(userLoggedIn),
    tap(() => {
      this.router.navigateByUrl('/')
    }),
    map(() => noAction())
  ))

  logout = createEffect(() => this.actions$.pipe(
    ofType(logout),
    exhaustMap(() => {
      return this.userService.logout().pipe(
        map(() => loggedOut({showMessage: true})),
        catchError(() => of(resetUserLoading()))
      )
    })
  ))

  loggedOut = createEffect(() => this.actions$.pipe(
    ofType(loggedOut),
    tap(({showMessage}) => {
      if (showMessage) this.snackbarService.addMessage({
        message: 'Erfolgreich abgemeldet',
      })
      this.router.navigateByUrl('/')
    }),
    map(() => noAction())
  ))

  fetchUserInfo = createEffect(() => this.actions$.pipe(
    ofType(fetchUserInfo),
    exhaustMap(() => {
      return this.userService.fetchUserInfo().pipe(
        map((user) => userInfoFetched({user})),
        catchError(() => of(loggedOut({showMessage: false})))
      )
    })
  ))

  markNotificationAsRead = createEffect(() => this.actions$.pipe(
    ofType(markNotificationAsRead),
    exhaustMap((action) => {
      return this.userService.markNotificationAsRead(action.id).pipe(
        map(() => markedNotificationAsRead()),
        catchError(() => of(resetUserLoading()))
      )
    })
  ))

  uploadAvatar = createEffect(() => this.actions$.pipe(
    ofType(uploadAvatar),
    exhaustMap((action) => {
      return this.userService.uploadAvatar(action.file).pipe(
        map((res) => avatarUploaded({avatarUrl: res.avatarUrl})),
        catchError((error: ServiceError) => {
          let message = 'Avatar konnte nicht hochgeladen werden'
          if (error.message === 'Maximum upload size exceeded') message = 'Die Datei ist zu groß oder hat ein ungültiges Format'
          this.snackbarService.addMessage({
            message,
            type: 'error',
            duration: 10000
          })
          return of(noAction())
        })
      )
    })
  ))

  avatarUploaded = createEffect(() => this.actions$.pipe(
    ofType(avatarUploaded),
    tap(() => {
      this.snackbarService.addMessage({
        message: 'Avatar erfolgreich hochgeladen',
      })
      this.router.navigateByUrl('/')
    })
  ), {dispatch: false})

  updateUser = createEffect(() => this.actions$.pipe(
    ofType(updateUser),
    exhaustMap((action) => this.userService.updateUser(action.user).pipe(
      map((user) => userUpdated({user})),
      catchError(() => of(resetUserLoading()))
    ))
  ))

  userUpdated = createEffect(() => this.actions$.pipe(
    ofType(userUpdated),
    tap(() => {
      this.snackbarService.addMessage({
        message: 'Benutzerinformationen erfolgreich aktualisiert'
      })
      this.router.navigateByUrl('/')
    }),
    map(action => userInfoFetched({user: action.user}))
  ))

  fetchNotificationPreferences = createEffect(() => this.actions$.pipe(
    ofType(fetchNotificationPreferences),
    exhaustMap(() => this.userService.fetchNotificationPreferences().pipe(
      map(preferences => notificationPreferencesFetched({preferences})),
      catchError(() => of(resetUserLoading()))
    ))
  ))

  updateNotificationPreferences = createEffect(() => this.actions$.pipe(
    ofType(updateNotificationPreferences),
    exhaustMap((action) => this.userService.updateNotificationPreferences(action.preferences).pipe(
      map(preferences => notificationPreferencesFetched({preferences})),
      catchError(() => of(resetUserLoading()))
    ))
  ))

  notificationPreferencesUpdated = createEffect(() => this.actions$.pipe(
    ofType(notificationPreferencesUpdated),
    tap(() => {
      this.snackbarService.addMessage({
        message: 'Einstellungen erfolgreich aktualisiert'
      })
    })
  ), {dispatch: false})

  verifyEmail = createEffect(() => this.actions$.pipe(
    ofType(verifyEmail),
    exhaustMap((action) => this.userService.verifyEmail({code: action.code}).pipe(
      map(user => emailVerified({user})),
      catchError(() => {
        this.router.navigateByUrl('/')
        return of()
      })
    ))
  ))

  emailVerified = createEffect(() => this.actions$.pipe(
    ofType(emailVerified),
    tap(() => {
      void this.router.navigateByUrl('/').then(() => {
        this.snackbarService.addMessage({
          message: 'E-Mail erfolgreich verifiziert'
        })
      })
    })
  ), {dispatch: false})

  sendEmailVerificationLink = createEffect(() => this.actions$.pipe(
    ofType(sendEmailVerificationLink),
    exhaustMap(() => this.userService.sendEmailVerificationLink().pipe(
      map(isSent => emailVerificationLinkSent({isSent})),
      catchError(() => of(emailVerificationLinkSent({isSent: false})))
    ))
  ))

  emailVerificationLinkSent = createEffect(() => this.actions$.pipe(
    ofType(emailVerificationLinkSent),
    tap(({isSent}) => {
      if (isSent) {
        this.snackbarService.addMessage({
          message: 'E-Mail erfolgreich gesendet'
        })
        return
      }

      this.snackbarService.addMessage({
        message: 'Es ist ein Fehler aufgetreten',
        type: 'error'
      })
    })
  ), {dispatch: false})

  requestPasswordResetLink = createEffect(() => this.actions$.pipe(
    ofType(requestPasswordResetLink),
    exhaustMap((action) => this.userService.requestPasswordResetLink(action.email).pipe(
      map((isSent) => passwordResetLinkRequested({isSent})),
      catchError(() => of(passwordResetLinkRequested({isSent: false})
      ))
    ))
  ))

  passwordResetLinkRequested = createEffect(() => this.actions$.pipe(
    ofType(passwordResetLinkRequested),
    tap(({isSent}) => {
      if (!isSent) {
        this.snackbarService.addMessage({
          message: 'Es ist ein Fehler aufgetreten',
          type: 'error'
        })
        return
      }
      this.snackbarService.addMessage({
        message: 'Link zum Zurücksetzen des Passworts versendet'
      })
    })
  ), {dispatch: false})

  resetPassword = createEffect(() => this.actions$.pipe(
    ofType(resetPassword),
    exhaustMap((action) => this.userService.resetPassword(action.newPassword, action.code).pipe(
      map(() => passwordResetDone({success: true})),
      catchError(() => of(passwordResetDone({success: false}))
      ))
    )))

  passwordResetDone = createEffect(() => this.actions$.pipe(
    ofType(passwordResetDone),
    tap(success => {
      if (!success.success) return
      this.snackbarService.addMessage({
        message: 'Passwort erfolgreich zurückgesetzt'
      })
      this.router.navigateByUrl('/')
    })
  ), {dispatch: false})
}
