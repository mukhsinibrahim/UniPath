package com.advising.planner.security;

import com.advising.planner.model.User;
import com.advising.planner.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Loads portal users by email address for Spring Security authentication.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String trimmedEmail = email == null ? "" : email.trim();

        User user = userRepository.findByEmailIgnoreCase(trimmedEmail)
                .orElseThrow(() -> {
                    log.warn("Authentication lookup failed: no user found for email='{}'", trimmedEmail);
                    return new UsernameNotFoundException("No user found with email: " + trimmedEmail);
                });

        String roleAuthority = "ROLE_" + user.getRole().name();
        boolean enabled = user.isEnabled();

        log.info("Loaded user for authentication: email='{}', authority='{}', enabled={}, accountStatus='{}'",
                user.getEmail(), roleAuthority, enabled, user.getAccountStatus());

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .disabled(!enabled)
                .authorities(List.of(new SimpleGrantedAuthority(roleAuthority)))
                .build();
    }
}
