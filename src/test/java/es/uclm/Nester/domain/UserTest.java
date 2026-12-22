package es.uclm.Nester.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void updatePasswordHashRejectsNullEmptyAndWhitespaceValues() {
        User user = new User(
                "Ana", "Demo", "ana@example.test", "600000001", "existing-hash",
                User.UserRole.INQUILINO);

        assertThrows(IllegalArgumentException.class, () -> user.updatePasswordHash(null));
        assertThrows(IllegalArgumentException.class, () -> user.updatePasswordHash(""));
        assertThrows(IllegalArgumentException.class, () -> user.updatePasswordHash("   \t"));
        assertEquals("existing-hash", user.getPassword());
    }
}
