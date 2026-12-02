package ch.no1hardy.service.scoring.web;

import ch.no1hardy.service.scoring.service.RescoringService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("hasRole('ADMIN')")
@AllArgsConstructor
public class ScoringController {
    private final RescoringService service;

    @PostMapping("/admin/rescore")
    public List<PointsChangeRes> rescoreEverything() {
        return service.rescoreEverything();
    }
}
