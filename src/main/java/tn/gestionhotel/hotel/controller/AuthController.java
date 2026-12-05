package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.LoginRequest;
import tn.gestionhotel.hotel.dto.LoginResponse;
import tn.gestionhotel.hotel.service.AuthService;

import java.sql.SQLException;

/**
 * Contrôleur pour les endpoints d'authentification.
 */
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** POST /api/v1/auth/login */
    public LoginResponse login(LoginRequest request) throws SQLException {
        return authService.login(request);
    }

    /** POST /api/v1/auth/logout */
    public void logout(String token) {
        authService.logout(token);
    }
}
