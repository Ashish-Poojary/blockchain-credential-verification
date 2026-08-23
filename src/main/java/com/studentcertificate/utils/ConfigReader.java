package com.studentcertificate.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class ConfigReader {

    private static final Properties PROPERTIES = new Properties();

    static {
        loadFromFile(Paths.get("config.properties"));
        loadFromClasspath("config.properties");
        loadFromClasspath("application.properties");
    }

    private ConfigReader() {
    }

    public static String getAdminEmail() {
        return firstNonBlank("admin.email", "email.from.address", "spring.mail.username");
    }

    public static String getDatabaseUrl() {
        return firstNonBlank("db.url", "spring.datasource.url");
    }

    public static String getDatabaseUser() {
        return firstNonBlank("db.username", "spring.datasource.username");
    }

    public static String getDatabasePassword() {
        return firstNonBlank("db.password", "spring.datasource.password");
    }

    public static String getEmailHost() {
        return firstNonBlank("email.smtp.host", "spring.mail.host");
    }

    public static String getEmailPort() {
        return firstNonBlank("email.smtp.port", "spring.mail.port");
    }

    public static String getEmailUsername() {
        return firstNonBlank("email.smtp.username", "spring.mail.username");
    }

    public static String getEmailPassword() {
        return firstNonBlank("email.smtp.password", "spring.mail.password").replace(" ", "");
    }

    public static String getCertificatesPath() {
        return firstNonBlank("storage.certificates.path", "certificates.path", "C:/certificates");
    }

    public static String getImagesPath() {
        return firstNonBlank("storage.images.path", "images.path", "C:/studentcertificate");
    }

    private static void loadFromFile(Path path) {
        if (!Files.exists(path)) {
            return;
        }

        try (InputStream inputStream = Files.newInputStream(path)) {
            PROPERTIES.load(inputStream);
        } catch (IOException ignored) {
        }
    }

    private static void loadFromClasspath(String resourceName) {
        try (InputStream inputStream = ConfigReader.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (inputStream != null) {
                PROPERTIES.load(inputStream);
            }
        } catch (IOException ignored) {
        }
    }

    private static String firstNonBlank(String... keys) {
        for (String key : keys) {
            String value = PROPERTIES.getProperty(key);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}