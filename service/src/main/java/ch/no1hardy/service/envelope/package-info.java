/**
 * The envelope every successful response is wrapped in: the body next to the GlobalData, which is built once, when the
 * body is written, from the logged-in user's latest unread notifications (ADR 0006).
 */
@ApplicationModule
package ch.no1hardy.service.envelope;

import org.springframework.modulith.ApplicationModule;
