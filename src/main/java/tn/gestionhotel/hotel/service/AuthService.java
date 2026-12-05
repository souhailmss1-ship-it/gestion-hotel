package tn.gestionhotel.hotel.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import tn.gestionhotel.hotel.dao.UserDAO;
import tn.gestionhotel.hotel.dto.LoginRequest;
import tn.gestionhotel.hotel.dto.LoginResponse;
import tn.gestionhotel.hotel.exception.BusinessException;
import tn.gestionhotel.hotel.exception.UnauthorizedException;
import tn.gestionhotel.hotel.model.User;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service d'authentification et de gestion des sessions.
 * Utilise BCrypt pour le hachage des mots de passe et des tokens opaques pour les sessions.
 */
public class AuthService {

    private final UserDAO userDAO;

    // Stockage des sessions en mémoire (token → User)
    // En production, utiliser Redis ou une table en base
    private final Map<String, User> sessions = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Authentifie un utilisateur et retourne un token de session.
     */
    public LoginResponse login(LoginRequest request) throws SQLException {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new BusinessException("L'email est obligatoire.");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException("Le mot de passe est obligatoire.");
        }

        User user = userDAO.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Email ou mot de passe incorrect."));

        // Vérifier le mot de passe avec BCrypt
        BCrypt.Result result = BCrypt.verifyer()
                .verify(request.getPassword().toCharArray(), user.getPasswordHash());

        if (!result.verified) {
            throw new UnauthorizedException("Email ou mot de passe incorrect.");
        }

        // Générer un token opaque
        String token = generateToken();
        sessions.put(token, user);

        // Construire la réponse
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole().name());

        return response;
    }

    /**
     * Déconnexion : supprime la session.
     */
    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /**
     * Récupère l'utilisateur associé au token.
     * Retourne null si le token est invalide.
     */
    public User getUserFromToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return sessions.get(token);
    }

    /**
     * Vérifie qu'un token est valide et retourne l'utilisateur.
     * Lève une UnauthorizedException si le token est invalide.
     */
    public User requireAuthentication(String token) {
        User user = getUserFromToken(token);
        if (user == null) {
            throw new UnauthorizedException("Token d'authentification invalide ou expiré.");
        }
        return user;
    }

    /**
     * Hache un mot de passe avec BCrypt.
     */
    public static String hashPassword(String plainPassword) {
        return BCrypt.withDefaults().hashToString(12, plainPassword.toCharArray());
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
