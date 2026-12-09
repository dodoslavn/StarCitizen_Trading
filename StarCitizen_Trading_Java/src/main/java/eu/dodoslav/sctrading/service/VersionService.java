package eu.dodoslav.sctrading.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Version shown on /about. Defaults to the Maven version baked into
 * application.yml at build time; the deploy can override it with the
 * SCTRADING_VERSION environment variable (OS env outranks application.yml in
 * Spring's property order), e.g. from the git SHA in Tomcat's setenv.sh.
 */
@Service
public class VersionService {

    private final String version;

    public VersionService(@Value("${sctrading.version:unknown}") String version) {
        this.version = version;
    }

    public String getVersion() {
        return version;
    }
}
