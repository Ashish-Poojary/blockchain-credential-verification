package mail;

import com.studentcertificate.utils.ConfigReader;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;

public class VerifierMail {

    public void sendCertificateMismatchEmail(String studentEmail, String studentUsn, String verifierMessage) throws MessagingException {
        sendMail(studentEmail, "Certificate Mismatch Notification - " + studentUsn, verifierMessage);
    }

    private void sendMail(String toAddress, String subject, String body) throws MessagingException {
        final String username = ConfigReader.getEmailUsername();
        final String password = ConfigReader.getEmailPassword();

        Properties properties = new Properties();
        properties.put("mail.smtp.host", ConfigReader.getEmailHost());
        properties.put("mail.smtp.port", ConfigReader.getEmailPort());
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "false");
        properties.put("mail.smtp.ssl.enable", "true");
        properties.put("mail.smtp.connectiontimeout", "15000");
        properties.put("mail.smtp.timeout", "15000");

        Session session = Session.getInstance(properties, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toAddress));
        message.setSubject(subject);
        message.setText(body);
        Transport.send(message);
    }
}