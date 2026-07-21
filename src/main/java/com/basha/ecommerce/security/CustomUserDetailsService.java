package com.basha.ecommerce.security;

import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    UserRepository userRepository;
    @Autowired
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(username)
                .orElseThrow(()->
                        new UsernameNotFoundException("User Not found"));
        return new org.springframework.security.core.userdetails.User(user.getEmail(),user.getPassword(),
                List.of( new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))) ;


    }

}
