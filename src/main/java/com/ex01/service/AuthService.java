package com.ex01.service;

import com.ex01.dto.*;
import com.ex01.entity.Employee;
import com.ex01.entity.Role;
import com.ex01.entity.Token;
import com.ex01.repository.EmployeeRepository;
import com.ex01.repository.RoleRepository;
import com.ex01.repository.TokenRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final TokenRepository tokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public String register(RegisterRequest request) {
        if (employeeRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new RuntimeException("Username đã tồn tại");
        }

        Set<String> requestRoles = request.getRoles() == null || request.getRoles().isEmpty()
                ? Set.of("EMPLOYEE")
                : request.getRoles();

        Set<Role> roles = new HashSet<>(requestRoles.stream()
                .map(roleName -> roleRepository.findByName(roleName)
                        .orElseThrow(() -> new RuntimeException("Role không tồn tại: " + roleName)))
                .toList());

        Employee employee = Employee.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .active(true)
                .roles(roles)
                .build();

        employeeRepository.save(employee);
        return "Đăng ký thành công";
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        Employee employee = employeeRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản"));

        String accessToken = jwtService.generateAccessToken(employee);
        String refreshToken = jwtService.generateRefreshToken(employee);

        saveToken(accessToken, "ACCESS", employee);
        saveToken(refreshToken, "REFRESH", employee);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public AuthResponse refresh(RefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        Token tokenInDb = tokenRepository.findByTokenValue(refreshToken)
                .orElseThrow(() -> new RuntimeException("Refresh Token không tồn tại"));

        if (Boolean.TRUE.equals(tokenInDb.getRevoked()) || Boolean.TRUE.equals(tokenInDb.getExpired())) {
            throw new RuntimeException("Refresh Token đã bị thu hồi hoặc hết hạn");
        }

        String type = jwtService.extractTokenType(refreshToken);
        if (!"REFRESH".equals(type)) {
            throw new RuntimeException("Token gửi lên không phải Refresh Token");
        }

        if (!jwtService.isTokenValid(refreshToken, tokenInDb.getEmployee())) {
            tokenInDb.setExpired(true);
            tokenRepository.save(tokenInDb);
            throw new RuntimeException("Refresh Token không hợp lệ");
        }

        Employee employee = tokenInDb.getEmployee();
        String newAccessToken = jwtService.generateAccessToken(employee);
        saveToken(newAccessToken, "ACCESS", employee);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public void logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return;
        }

        String accessToken = authHeader.substring(7);

        Token tokenInDb = tokenRepository.findByTokenValue(accessToken)
                .orElseThrow(() -> new RuntimeException("Token không tồn tại trong database"));

        Employee employee = tokenInDb.getEmployee();

        List<Token> validTokens = tokenRepository
                .findAllByEmployeeAndRevokedFalseAndExpiredFalse(employee)
                .stream()
                .peek(token -> {
                    token.setRevoked(true);
                    token.setExpired(true);
                })
                .toList();

        tokenRepository.saveAll(validTokens);
        SecurityContextHolder.clearContext();
    }

    private void saveToken(String tokenValue, String tokenType, Employee employee) {
        Token token = Token.builder()
                .tokenValue(tokenValue)
                .tokenType(tokenType)
                .revoked(false)
                .expired(false)
                .employee(employee)
                .build();

        tokenRepository.save(token);
    }
}
