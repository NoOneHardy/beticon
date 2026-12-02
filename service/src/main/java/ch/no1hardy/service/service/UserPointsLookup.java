package ch.no1hardy.service.service;

import java.util.Collection;
import java.util.Map;

public interface UserPointsLookup {
    Map<String, UserPoints> getPointsByUserId(Collection<String> userIds);
}
