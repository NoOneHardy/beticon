package ch.no1hardy.service.controller;

import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.service.BetPlacementService;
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
    private final BetPlacementService service;

    @PutMapping("/game/{id}/bet")
    public BetGameRes uploadBet(@PathVariable("id") String id, @RequestBody BetReq dto) {
        return service.uploadBet(id, dto);
    }

    @PutMapping("/group/{id}/bets")
    public GroupRes updateBets(@PathVariable("id") String id, @RequestBody List<BetReq> bets) {
        return service.updateBets(id, bets);
    }
}
