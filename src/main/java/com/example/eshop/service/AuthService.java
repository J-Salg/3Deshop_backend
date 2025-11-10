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
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserMapper userMapper;

    @Transactional
    public AuthResponse register(RegisterRequest request){

        if(userRepository.existsByUsername(request.getUsername())){
            throw new DuplicateResourceException("User", "username", request.getUsername());
        }

        if(userRepository.existsByEmail(request.getEmail())){
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);

        Cart cart = Cart.builder()
                .user(savedUser)
                .build();
        cartRepository.save(cart);

        String token = jwtService.generateToken(savedUser);

        return userMapper.toAuthResponse(token, savedUser);
    }

    public AuthResponse login(LoginRequest request){
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        User user = (User) authentication.getPrincipal();

        String token = jwtService.generateToken(user);

        return userMapper.toAuthResponse(token, user);
    }

    public AuthResponse refreshToken(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username)
                );

        String token = jwtService.generateRefreshToken(user);

        return userMapper.toAuthResponse(token, user);
    }

}
