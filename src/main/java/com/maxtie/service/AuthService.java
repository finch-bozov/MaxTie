package com.maxtie.service;

import com.maxtie.dto.request.LoginRequest;
import com.maxtie.dto.request.RegisterRequest;
import com.maxtie.dto.response.AuthResponse;
import com.maxtie.entity.Player;
import com.maxtie.repository.PlayerRepository;
import com.maxtie.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    public AuthResponse register(RegisterRequest req) {
        if (playerRepository.existsByUsername(req.username()))
            throw new IllegalArgumentException("Username already taken");
        if (req.email() != null && playerRepository.existsByEmail(req.email()))
            throw new IllegalArgumentException("Email already in use");

        Player player = new Player();
        player.setUsername(req.username());
        player.setPasswordHash(passwordEncoder.encode(req.password()));
        player.setName(req.name());
        player.setEmail(req.email());
        player.setFirstName(req.firstName());
        player.setLastName(req.lastName());
        player.setAge(req.age());
        player.setPreferredPositions(req.preferredPositions());
        player.setRegion(req.region());
        playerRepository.save(player);

        return new AuthResponse(jwtUtils.generate(player.getUsername()));
    }

    public AuthResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.username(), req.password())
        );
        return new AuthResponse(jwtUtils.generate(auth.getName()));
    }
}
