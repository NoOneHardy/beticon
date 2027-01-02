package ch.no1hardy.service.dashboard.web;

import java.time.LocalDateTime;
import java.util.Optional;

public record BeforeRes(Optional<LocalDateTime> firstKickoff, int betsPlaced, int betsPossible) {
}
