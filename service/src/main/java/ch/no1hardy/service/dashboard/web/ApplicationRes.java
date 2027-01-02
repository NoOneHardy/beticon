package ch.no1hardy.service.dashboard.web;

import java.util.Optional;

public record ApplicationRes(ApplicationStatus status, Optional<PaymentRes> payment) {
}
