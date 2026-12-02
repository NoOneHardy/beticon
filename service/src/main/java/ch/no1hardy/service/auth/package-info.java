/**
 * All security: login and logout, JWT, the authentication filter and the logged-in user's identity. It sits at the
 * bottom of the module graph and gets credentials through interfaces it owns (ADR 0003).
 */
@ApplicationModule
package ch.no1hardy.service.auth;

import org.springframework.modulith.ApplicationModule;
