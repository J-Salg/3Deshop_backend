package com.example.eshop.mapper;

import com.example.eshop.dto.auth.AuthResponse;
import com.example.eshop.dto.auth.RegisterRequest;
import com.example.eshop.dto.user.UserResponse;
import com.example.eshop.entity.Role;
import com.example.eshop.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toUserResponse(User user){
        if(user == null){
            return null;
        }

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .createdAt(user.getCreatedAt())
                .enabled(user.isEnabled())
                .build();
    }

    public AuthResponse toAuthResponse(String token, User user){
        if(user == null){
            return null;
        }

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    public User toEntity(RegisterRequest request, String encodedPassword){
        if(request == null){
            return null;
        }

        return User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(encodedPassword)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();
    }

}
