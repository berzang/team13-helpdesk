package edu.team13.helpdesk.config;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.persistence.UserAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class HelpdeskUser implements UserDetails {

    private final Actor actor;
    private final String name;
    private final String email;
    private final String passwordHash;

    public HelpdeskUser(UserAccount account) {
        this.actor = account.toActor();
        this.name = account.getName();
        this.email = account.getEmail();
        this.passwordHash = account.getPasswordHash();
    }

    public Actor actor() {
        return actor;
    }

    public String name() {
        return name;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + actor.role().name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
