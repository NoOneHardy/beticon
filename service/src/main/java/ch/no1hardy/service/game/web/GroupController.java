package ch.no1hardy.service.game.web;

import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.GroupService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/group")
@AllArgsConstructor
public class GroupController {
    private final GroupService service;

    @GetMapping()
    public OverviewRes getGroups() {
        return service.getOverview();
    }

    @GetMapping("/{id}")
    public GroupRes getGroup(@PathVariable("id") String id) {
        return service.getGroup(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public List<GroupOptionRes> listAll() {
        return service.listOptions();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping()
    public GroupRes create(@RequestBody GroupReq dto) {
        return service.create(dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/results")
    public GroupRes updateResults(@PathVariable("id") String id, @RequestBody List<ResultReq> results) {
        return service.updateResults(id, results);
    }
}
