package com.homso.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;

import com.homso.entity.User;
import com.homso.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        try {

            String authorization =
                    request.getHeader(
                            HttpHeaders.AUTHORIZATION);

            if (authorization != null
                    && authorization.startsWith("Bearer ")
                    && SecurityContextHolder.getContext()
                        .getAuthentication() == null) {

                String token =
                        authorization.substring(7).trim();

                if (jwtUtil.isTokenValid(token)) {

                    String email =
                            jwtUtil.extractEmail(token);

                    String tokenRole =
                            jwtUtil.extractRole(token);

                    User user = userRepository
                            .findByEmail(email)
                            .orElse(null);

                    if (user != null
                            && Boolean.TRUE.equals(user.getActive())
                            && user.getRole() != null
                            && user.getRole().name()
                                    .equals(tokenRole)) {

                        SimpleGrantedAuthority authority =
                                new SimpleGrantedAuthority(
                                        "ROLE_" +
                                        user.getRole().name());

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        user.getEmail(),
                                        null,
                                        List.of(authority));

                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);
                    }
                }
            }

        } catch (Exception ex) {

            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}