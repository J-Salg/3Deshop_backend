package com.example.eshop.service;

import com.example.eshop.dto.user.UpdateUserRequest;
import com.example.eshop.dto.user.UserResponse;
import com.example.eshop.entity.User;
import com.example.eshop.exception.DuplicateResourceException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.UserMapper;
import com.example.eshop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("User Service Unit Tests")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User user;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(10L);
        user.setUsername("john");
        user.setEmail("john@example.com");

        userResponse = new UserResponse();
        userResponse.setId(10L);
        userResponse.setUsername("john");
        userResponse.setEmail("john@example.com");

        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("john");
        SecurityContext sc = mock(SecurityContext.class);
        when(sc.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(sc);
    }

    @Test
    void getCurrentUserProfile_success() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userMapper.toUserResponse(user)).thenReturn(userResponse);

        UserResponse resp = userService.getCurrentUserProfile();

        assertNotNull(resp);
        assertEquals("john", resp.getUsername());
    }

    @Test
    void getCurrentUser_userNotFound_throws() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> userService.getCurrentUser());

        assertTrue(ex.getMessage().toLowerCase().contains("user"));
    }

    @Test
    void updateCurrentUserProfile_duplicateEmail_throws() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        UpdateUserRequest req = new UpdateUserRequest();
        req.setEmail("other@example.com");

        when(userRepository.existsByEmail("other@example.com")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.updateCurrentUserProfile(req));

        assertTrue(ex.getMessage().toLowerCase().contains("user"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateCurrentUserProfile_passwordEncoded_andSaved() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        UpdateUserRequest req = new UpdateUserRequest();
        req.setPassword("newpass");

        when(passwordEncoder.encode("newpass")).thenReturn("encoded-pass");

        User saved = new User();
        saved.setId(user.getId());
        saved.setUsername(user.getUsername());
        saved.setEmail(user.getEmail());
        saved.setPassword("encoded-pass");

        when(userRepository.save(any(User.class))).thenReturn(saved);
        UserResponse resp = new UserResponse();
        resp.setId(saved.getId());
        resp.setUsername(saved.getUsername());
        resp.setEmail(saved.getEmail());
        when(userMapper.toUserResponse(saved)).thenReturn(resp);

        UserResponse result = userService.updateCurrentUserProfile(req);

        assertNotNull(result);
        verify(passwordEncoder).encode("newpass");
        verify(userRepository).save(any(User.class));
        assertEquals(saved.getUsername(), result.getUsername());
    }
}