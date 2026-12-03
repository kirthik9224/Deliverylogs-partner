package com.deliverylog.security;

import com.deliverylog.entity.User;
import com.deliverylog.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String trimmed = identifier == null ? "" : identifier.trim();
        User user = userRepository.findByEmailIgnoreCase(trimmed)
                .or(() -> userRepository.findByMobileNumber(trimmed))
                .orElseThrow(() -> new UsernameNotFoundException("User not found for identifier"));
        return new UserPrincipal(user);
    }
}
