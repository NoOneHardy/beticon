/**
 * The Bets users place on Games, with their Jokers. It tells {@code game} about them through the interface
 * {@code game} owns (ADR 0006), and other modules through lookups by id (ADR 0005).
 */
@ApplicationModule
package ch.no1hardy.service.bet;

import org.springframework.modulith.ApplicationModule;
