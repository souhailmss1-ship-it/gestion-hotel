package tn.gestionhotel.hotel.dto;

/**
 * DTO pour les réponses d'authentification (login).
 * Contient le token et les informations de base de l'utilisateur.
 */
public class LoginResponse {

    private String token;
    private int userId;
    private String fullName;
    private String email;
    private String role;

    public LoginResponse() {
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
