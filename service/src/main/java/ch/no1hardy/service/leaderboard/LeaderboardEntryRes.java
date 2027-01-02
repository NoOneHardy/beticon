package ch.no1hardy.service.leaderboard;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record LeaderboardEntryRes(@JsonUnwrapped RankingRes ranking, int position, boolean isMe) {
}
