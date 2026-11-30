/**
 * Everything about Points: Scoring, the Points breakdown, rescoring and the stored Points with their totals. It tells
 * {@code game} and {@code user} about them through the interfaces they own (ADR 0006), and other modules through
 * lookups by id (ADR 0005).
 */
@ApplicationModule
package ch.no1hardy.service.scoring;

import org.springframework.modulith.ApplicationModule;
