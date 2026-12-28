package edu.team13.helpdesk.user.web;

import edu.team13.helpdesk.config.HelpdeskUser;
import edu.team13.helpdesk.user.domain.Role;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProfileController {

    @GetMapping("/api/me")
    public Profile me(@AuthenticationPrincipal HelpdeskUser user) {
        return new Profile(user.actor().id(), user.name(), user.actor().role());
    }

    public record Profile(long id, String name, Role role) {
    }
}
