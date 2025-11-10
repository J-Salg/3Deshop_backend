package com.example.eshop.service;

import com.example.eshop.dto.auth.AuthResponse;
import com.example.eshop.dto.auth.LoginRequest;
import com.example.eshop.dto.auth.RegisterRequest;
import com.example.eshop.entity.Cart;
import com.example.eshop.entity.Role;
import com.example.eshop.entity.User;
import com.example.eshop.exception.DuplicateResourceException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.UserMapper;
import com.example.eshop.repository.CartRepository;
import com.example.eshop.repository.UserRepository;
import com.example.eshop.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User user;
    private Cart cart;

    @BeforeEach
    void setUp(){
        new RegisterRequest();
        registerRequest = RegisterRequest.builder()
                .username("testUser")
                .email("test@example.com")
                .password("password123")
                .firstName("Test")
                .lastName("User")
                .build();

        loginRequest = LoginRequest.builder()
                .username("testUser")
                .password("password123")
                .build();

        user = User.builder()
                .id(1L)
                .username("testUser")
                .email("test@example.com")
                .password("encodedPassword")
                .firstName("Test")
                .lastName("User")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        cart = Cart.builder()
                .id(1L)
                .user(user)
                .build();
    }

    @Test
    @DisplayName("Should register user successfully")
    void shouldRegisterUserSuccessfully(){
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(jwtService.generateToken(any(User.class))).thenReturn("test-token");

        AuthResponse expectedResponse = AuthResponse.builder()
                .token("test-token")
                .id(1L)
                .username("testUser")
                .email("test@example.com")
                .role("ROLE_USER")
                .build();

        when(userMapper.toAuthResponse(anyString(), any(User.class))).thenReturn(expectedResponse);

        AuthResponse response = authService.register(registerRequest);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("test-token");
        assertThat(response.getUsername()).isEqualTo("testUser");
        assertThat(response.getEmail()).isEqualTo("test@example.com");

        verify(userRepository).existsByUsername("testUser");
        verify(userRepository).existsByEmail("test@example.com");
        verify(userRepository).save(any(User.class));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    @DisplayName("Should throw exception when username already exists")
    void shouldThrowExceptionWhenUsernameAlreadyExists(){
        when(userRepository.existsByUsername(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("username");

        verify(userRepository).existsByUsername("testUser");
        verify(userRepository, never()).save(any());

    }

    @Test
    @DisplayName("Should login successfully")
    void shouldLoginSuccessfully() {
        Authentication authentication = mock(Authentication.class);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(user);
        when(jwtService.generateToken(any(User.class))).thenReturn("test-token");

        AuthResponse expectedResponse = AuthResponse.builder()
                .token("test-token")
                .id(1L)
                .username("testuser")
                .build();

        when(userMapper.toAuthResponse(anyString(), any(User.class)))
                .thenReturn(expectedResponse);

        AuthResponse response = authService.login(loginRequest);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("test-token");

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateToken(user);
    }

    @Test
    @DisplayName("Should refresh token successfully")
    void shouldRefreshTokenSuccessfully() {
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.of(user));
        when(jwtService.generateRefreshToken(any(User.class))).thenReturn("refresh-token");

        AuthResponse expectedResponse = AuthResponse.builder()
                .token("refresh-token")
                .id(1L)
                .username("testUser")
                .build();

        when(userMapper.toAuthResponse(anyString(), any(User.class)))
                .thenReturn(expectedResponse);

        AuthResponse response = authService.refreshToken("testUser");

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("refresh-token");

        verify(userRepository).findByUsername("testUser");
        verify(jwtService).generateRefreshToken(user);
    }

    @Test
    @DisplayName("Should throw exception when user not found for refresh token")
    void shouldThrowExceptionWhenUserNotFoundForRefresh() {
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken("nonexistent"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");

        verify(userRepository).findByUsername("nonexistent");
    }

}
