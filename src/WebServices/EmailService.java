package WebServices;

import java.util.Properties;
import jakarta.mail.*;
import jakarta.mail.internet.*;

public class EmailService {

    private static Session getSession() {
        Properties props = new Properties();

        // Configuración para MailHog
        props.put("mail.smtp.host", "localhost");
        props.put("mail.smtp.port", "1025");
        props.put("mail.smtp.auth", "false");
        props.put("mail.smtp.starttls.enable", "false");

        return Session.getInstance(props);
    }

    public static void enviarCorreoHTML(String destino, String asunto, String html)
            throws MessagingException {

        Message message = new MimeMessage(getSession());
        message.setFrom(new InternetAddress("no-reply@culturarte.com"));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
        message.setSubject(asunto);

        message.setContent(html, "text/html; charset=UTF-8");

        Transport.send(message);

        System.out.println("📧 Email enviado a " + destino);
    }
}
