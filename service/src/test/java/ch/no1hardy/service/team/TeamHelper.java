package ch.no1hardy.service.team;

import ch.no1hardy.service.team.web.TeamReq;

import java.util.UUID;

public abstract class TeamHelper {
    public static String createTeam(TeamService service) {
        return service.create(new TeamReq("Team " + UUID.randomUUID(), "flag", "TST")).id();
    }
}
