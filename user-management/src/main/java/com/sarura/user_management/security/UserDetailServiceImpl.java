package com.sarura.user_management.security;

import com.sarura.user_management.entities.User;
import com.sarura.user_management.exceptions.UserNotFoundException;
import com.sarura.user_management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailServiceImpl implements UserDetailsService {
    private final UserRepository userRepository;
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        User user =userRepository.findByEmail(email)
                .orElseThrow(()-> new UserNotFoundException("Customer with email "+ email + " is not found"));
        List<SimpleGrantedAuthority> authorities= user.getRole().getAuthorities();

        return new  org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                authorities
        );
    }
}
