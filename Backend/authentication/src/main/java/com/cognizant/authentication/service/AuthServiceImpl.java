package com.cognizant.authentication.service;

import com.cognizant.authentication.dto.*;
import com.cognizant.authentication.externalService.UserServiceClient;
import com.cognizant.authentication.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserServiceClient userServiceClient;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public RegisterResponseDto createUsers(RegisterRequestDto registerRequestDto) {

        registerRequestDto.setPassword(
                passwordEncoder.encode(registerRequestDto.getPassword()));

        return userServiceClient.createUser(registerRequestDto);
    }

    @Override
    public LoginResponseDto login(LoginRequestDto loginRequestDto){

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequestDto.getEmail(), loginRequestDto.getPassword())
        );

        UserDetails userDetails=(UserDetails) authentication.getPrincipal();

        String token=jwtTokenProvider.generateToken(userDetails);

        // Get user details including userId
        UserDto user = userServiceClient.findByEmail(loginRequestDto.getEmail());

        return LoginResponseDto.builder()
                .email(authentication.getName())
                .token(token)
                .role(userDetails.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority())
                .userId(user.getUserId())
                .build();
    }
}
