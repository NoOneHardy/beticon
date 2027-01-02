package ch.no1hardy.service.dashboard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("beticon.participation")
public record ParticipationProperties(int fee, List<Integer> payoutShares, String twintNumber) {
}
