package ch.no1hardy.service.dashboard.web;

import java.util.List;

public record JackpotRes(int amount, int players, int fee, List<PaidPlaceRes> paidPlaces) {
}
