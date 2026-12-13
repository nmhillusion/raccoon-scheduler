package tech.nmhillusion.raccoon_scheduler.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * created date: 2026-12-13
 */
class FirebaseConfigConstantTest {

    @Test
    void envValueWinsWhenSet() {
        assertEquals(
                "/etc/secrets/service-acc.json"
                , FirebaseConfigConstant.resolveCredentialFilePath(
                        "C:\\Users\\nmhil\\OneDrive\\Sync\\data\\service-acc.json"
                        , "/etc/secrets/service-acc.json"
                )
        );
    }

    @Test
    void yamlValueIsUsedWhenEnvIsBlank() {
        assertEquals(
                "C:\\Users\\nmhil\\OneDrive\\Sync\\data\\service-acc.json"
                , FirebaseConfigConstant.resolveCredentialFilePath(
                        "C:\\Users\\nmhil\\OneDrive\\Sync\\data\\service-acc.json"
                        , "   "
                )
        );
    }

    @Test
    void blankIsReturnedWhenBothAreBlank() {
        assertEquals(
                ""
                , FirebaseConfigConstant.resolveCredentialFilePath("", null)
        );
    }
}
