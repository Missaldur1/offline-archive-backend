package cl.offlinearchive.auth;

import cl.offlinearchive.auth.dto.LoginRequest;
import cl.offlinearchive.auth.dto.RegistroRequest;
import cl.offlinearchive.auth.dto.CambiarPasswordRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordValidationTest {
    private final jakarta.validation.Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test void rechazaMasDe72BytesEnTodasLasOperaciones() {
        var login = new LoginRequest("cliente@gmail.com", "\u00e9".repeat(37));
        assertTrue(validator.validate(login).stream().anyMatch(v -> v.getMessage().contains("72 bytes")));
        var registro = new RegistroRequest();
        registro.setPassword("\u00e9".repeat(37));
        assertTrue(validator.validate(registro).stream().anyMatch(v -> v.getMessage().contains("72 bytes")));
        var cambio = new CambiarPasswordRequest("\u00e9".repeat(37), "\u00e9".repeat(37));
        assertEquals(2, validator.validate(cambio).stream().filter(v -> v.getMessage().contains("72 bytes")).count());
    }

    @Test void admiteLimiteYContrasenaExistenteCortaEnLogin() {
        assertTrue(validator.validate(new LoginRequest("cliente@gmail.com", "\u00e9".repeat(36))).isEmpty());
        assertTrue(validator.validate(new LoginRequest("cliente@gmail.com", "abc")).isEmpty());
        assertTrue(validator.validate(new CambiarPasswordRequest("abc", "\u00e9".repeat(36))).isEmpty());
    }
}
