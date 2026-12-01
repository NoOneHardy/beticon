package ch.no1hardy.service.user.web;

import ch.no1hardy.service.user.service.ApplicationService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@AllArgsConstructor
public class ApplicationController {
    private final ApplicationService service;

    @GetMapping("/user/{id}/confirm")
    public UserRes confirmUser(@PathVariable String id) {
        return service.approveUser(id);
    }

    @GetMapping("/user/{id}/deny")
    public UserRes denyUser(@PathVariable String id) {
        return service.denyUser(id);
    }
}
