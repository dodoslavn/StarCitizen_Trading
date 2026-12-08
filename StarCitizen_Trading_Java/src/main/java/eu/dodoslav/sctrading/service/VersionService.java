package eu.dodoslav.sctrading.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Deployed version string. Prefers a VERSION file at the working directory
 * (written at build time from the git SHA), falling back to the Maven version.
 */
@Service
public class VersionService {

    private final String version;

    public VersionService(@Value("${sctrading.version:unknown}") String buildVersion) {
        this.version = readVersionFile().orElse(buildVersion);
    }

    public String getVersion() {
        return version;
    }

    private static java.util.Optional<String> readVersionFile() {
        try {
            Path path = Path.of("VERSION");
            if (!Files.isReadable(path)) return java.util.Optional.empty();
            String v = Files.readString(path).trim();
            return v.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(v);
        } catch (IOException e) {
            return java.util.Optional.empty();
        }
    }
}
