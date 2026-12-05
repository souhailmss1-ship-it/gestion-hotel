package tn.gestionhotel.hotel;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.gestionhotel.hotel.service.AuthService;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests unitaires pour la sécurité et BCrypt")
class PasswordSecurityTest {

    @Test
    @DisplayName("Le hachage BCrypt produit un hash valide et vérifiable")
    void testBCryptHashAndVerify() {
        String plainPassword = "AdminSecretPassword123!";
        String hash = AuthService.hashPassword(plainPassword);

        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$12$"), "Le hash doit utiliser l'algorithme 2a avec un coût de 12");

        BCrypt.Result result = BCrypt.verifyer().verify(plainPassword.toCharArray(), hash);
        assertTrue(result.verified, "Le mot de passe correct doit être validé");

        BCrypt.Result wrongResult = BCrypt.verifyer().verify("WrongPassword".toCharArray(), hash);
        assertFalse(wrongResult.verified, "Un mauvais mot de passe doit échouer");
    }
}
