package com.basha.ecommerce.security;

import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    private User createUser(Long id, String userName, String password, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(userName);
        user.setPassword(password);
        user.setRole(role);
        return user;
    }
    @Test
    void loadUserByUsernameShouldReturnUserDetailsSuccessfully() {
        //Arrange
        User user = createUser(1L, "test@example.com", "password", Role.USER);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        //Act
        UserDetails result = customUserDetailsService.loadUserByUsername("test@example.com");

        //Assert
        assertNotNull(result);
        assertEquals(user.getEmail(), result.getUsername());
        assertEquals(user.getPassword(), result.getPassword());
        assertEquals(
                "ROLE_USER",
                result.getAuthorities().iterator().next().getAuthority()
        );
    }

    @Test
    void loadUserByUsernameShouldThrowUsernameNotFoundExceptionWhenUserNotFound() {
        //Arrange
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        //Act & Assert
     UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class, () -> {
            customUserDetailsService.loadUserByUsername("nonexistent@example.com");
        });
     assertEquals("User Not found", ex.getMessage());

    }
}