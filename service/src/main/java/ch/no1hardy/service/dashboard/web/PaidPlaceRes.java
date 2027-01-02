package ch.no1hardy.service.dashboard.web;

import java.math.BigDecimal;
import java.util.Optional;

public record PaidPlaceRes(int place, int share, BigDecimal amount, Optional<WinnerRes> winner) {
}
