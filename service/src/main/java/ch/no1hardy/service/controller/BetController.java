package ch.no1hardy.service.controller;

import ch.no1hardy.service.front.game.BetGameRes;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.front.group.GroupRes;
import ch.no1hardy.service.service.BetService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("isAuthenticated()")
@AllArgsConstructor
public class BetController {
    private final BetService service;

    @PutMapping("/game/{id}/bet")
    public BetGameRes uploadBet(@PathVariable("id") String id, @RequestBody BetReq dto) {
        return service.uploadBet(id, dto);
    }

    @PutMapping("/group/{id}/bets")
    public GroupRes updateBets(@PathVariable("id") String id, @RequestBody List<BetReq> bets) {
        return service.updateBets(id, bets);
    }
}
