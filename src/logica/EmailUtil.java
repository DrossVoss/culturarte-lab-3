package logica;

import java.util.Properties;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.io.UnsupportedEncodingException;

public class EmailUtil {

    public static void enviarEmailHTML(String destinatario, String asunto, String cuerpoHTML) throws MessagingException, UnsupportedEncodingException {
        // Configuración del servidor SMTP (para pruebas con DevNull o Gmail)
        Properties props = new Properties();
        props.put("mail.smtp.host", "localhost"); // DevNull o servidor local
        props.put("mail.smtp.port", "1025");        // puerto por defecto para mailhog
        props.put("mail.smtp.auth", "false");

        // Si querés probar con Gmail, cambiá a:
        /*
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
         */
        Session session = Session.getInstance(props);

        MimeMessage mensaje = new MimeMessage(session);
        mensaje.setFrom(new InternetAddress("no-reply@culturarte.com", "Culturarte"));
        mensaje.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
        mensaje.setSubject(asunto, "UTF-8");
        mensaje.setContent(cuerpoHTML, "text/html; charset=UTF-8");

        System.out.println("SMTP HOST: " + props.getProperty("mail.smtp.host"));
        System.out.println("SMTP PORT: " + props.getProperty("mail.smtp.port"));
        System.out.println("AUTENTICACIÓN: " + props.getProperty("mail.smtp.auth"));

        Transport.send(mensaje);
        System.out.println("📧 Email enviado a: " + destinatario);
    }
}
