package ch.no1hardy.service.auth.domain;

import ch.no1hardy.service.auth.Credentials;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record AuthenticatedUser(Credentials credentials) implements UserDetails {
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + credentials.role()));
    }

    @Override
    public String getPassword() {
        return credentials.passwordHash();
    }

    /**
     * What Spring Security calls the username is the user's id, which tokens carry as their subject.
     */
    @Override
    public String getUsername() {
        return credentials.userId();
    }
}
