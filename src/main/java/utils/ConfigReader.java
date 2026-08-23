package utils;

public final class ConfigReader {

    private ConfigReader() {
    }

    public static String getAdminEmail() {
        return com.studentcertificate.utils.ConfigReader.getAdminEmail();
    }

    public static String getDatabaseUrl() {
        return com.studentcertificate.utils.ConfigReader.getDatabaseUrl();
    }

    public static String getDatabaseUser() {
        return com.studentcertificate.utils.ConfigReader.getDatabaseUser();
    }

    public static String getDatabasePassword() {
        return com.studentcertificate.utils.ConfigReader.getDatabasePassword();
    }

    public static String getEmailHost() {
        return com.studentcertificate.utils.ConfigReader.getEmailHost();
    }

    public static String getEmailPort() {
        return com.studentcertificate.utils.ConfigReader.getEmailPort();
    }

    public static String getEmailUsername() {
        return com.studentcertificate.utils.ConfigReader.getEmailUsername();
    }

    public static String getEmailPassword() {
        return com.studentcertificate.utils.ConfigReader.getEmailPassword();
    }

    public static String getCertificatesPath() {
        return com.studentcertificate.utils.ConfigReader.getCertificatesPath();
    }

    public static String getImagesPath() {
        return com.studentcertificate.utils.ConfigReader.getImagesPath();
    }
}