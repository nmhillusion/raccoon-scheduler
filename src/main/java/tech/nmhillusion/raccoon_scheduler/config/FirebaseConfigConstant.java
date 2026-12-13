package tech.nmhillusion.raccoon_scheduler.config;

import tech.nmhillusion.n2mix.helper.YamlReader;
import tech.nmhillusion.n2mix.helper.firebase.FirebaseConfig;

import java.io.InputStream;

import static tech.nmhillusion.n2mix.helper.log.LogHelper.getLogger;

/**
 * date: 2022-11-25
 * <p>
 * created-by: nmhillusion
 */

public class FirebaseConfigConstant {
    static final String SERVICE_ACCOUNT_PATH_ENV = "FIREBASE_SERVICE_ACCOUNT_PATH";

    private static final FirebaseConfigConstant instance = new FirebaseConfigConstant();
    private final FirebaseConfig firebaseConfig = new FirebaseConfig();

    private FirebaseConfigConstant() {
        final boolean configEnable = getConfig("config.enable", boolean.class);
        final String projectId = getConfig("service-account.project-id", String.class);
        final String yamlCredentialFilePath = getConfig("service-account.path", String.class);
        final String credentialFilePath = resolveCredentialFilePath(
                yamlCredentialFilePath
                , System.getenv(SERVICE_ACCOUNT_PATH_ENV)
        );

        getLogger(this).info("configEnable: " + configEnable);
        getLogger(this).info("projectId: " + projectId);
        getLogger(this).info("credentialFilePath: " + credentialFilePath);

        if (configEnable && (null == credentialFilePath || credentialFilePath.isBlank())) {
            getLogger(this).warn("Firebase is enabled but no service account path is configured. Set the "
                    + SERVICE_ACCOUNT_PATH_ENV + " environment variable or service-account.path in app-config/firebase.yml.");
        }

        firebaseConfig
                .setEnable(configEnable)
                .setServiceAccountConfig(new FirebaseConfig.ServiceAccountConfig()
                        .setProjectId(projectId)
                        .setCredentialFilePath(credentialFilePath)
                );
    }

    /**
     * Prefers the environment value when it is set, so each host can point at its own
     * credential file without editing the committed YAML. Falls back to the YAML value.
     */
    static String resolveCredentialFilePath(String yamlValue, String envValue) {
        if (null != envValue && !envValue.isBlank()) {
            return envValue;
        }
        return yamlValue;
    }

    public static FirebaseConfigConstant getInstance() {
        return instance;
    }

    public <T> T getConfig(String key, Class<T> classToObtain) {
        try {
            try (InputStream is = getClass().getClassLoader().getResourceAsStream("app-config/firebase.yml")) {
                return new YamlReader(is).getProperty(key, classToObtain);
            }
        } catch (Exception ex) {
            getLogger(this).error(ex);
            return null;
        }
    }

    public FirebaseConfig getFirebaseConfig() {
        return firebaseConfig;
    }
}
