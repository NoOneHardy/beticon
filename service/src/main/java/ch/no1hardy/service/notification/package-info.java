/**
 * Delivers notifications, in the app and by email. The modules that own a fact send their own content (ADR 0003). It
 * owns the types of notifications and what a user opted out of.
 */
@ApplicationModule
package ch.no1hardy.service.notification;

import org.springframework.modulith.ApplicationModule;
