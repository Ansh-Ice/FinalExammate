package com.example.finalexam;

import android.content.Context;
import android.os.AsyncTask;
import android.widget.Toast;
import java.util.List;
import java.util.Properties;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class JavaMailAPI extends AsyncTask<Void, Void, String> {
    private Context context;
    private List<String> emailList;  // For bulk email sending
    private String subject;
    private String message;

    // Constructor for sending single email
    public JavaMailAPI(Context context, String email, String subject, String message) {
        this.context = context;
        this.emailList = List.of(email);  // For single email
        this.subject = subject;
        this.message = message;
    }

    // Constructor for sending bulk emails
    public JavaMailAPI(Context context, List<String> emailList, String subject, String message) {
        this.context = context;
        this.emailList = emailList;
        this.subject = subject;
        this.message = message;
    }

    @Override
    protected String doInBackground(Void... voids) {
        final String senderEmail = "examate444@gmail.com"; // Use your email
        final String senderPassword = "oxoqyoilnmqnrjdo";  // Use App Password if using Gmail

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.socketFactory.port", "465");
        props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.port", "465");

        // Get the session object
        Session session = Session.getDefaultInstance(props,
                new javax.mail.Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(senderEmail, senderPassword);
                    }
                });

        try {
            // Loop through all the emails in the list (for bulk emails)
            for (String email : emailList) {
                MimeMessage mm = new MimeMessage(session);
                mm.setFrom(new InternetAddress(senderEmail));
                mm.addRecipient(Message.RecipientType.TO, new InternetAddress(email));
                mm.setSubject(subject);
                mm.setContent(message, "text/html; charset=utf-8");

                // Send email to each recipient
                Transport.send(mm);
            }
            return "Emails sent successfully";  // Success message
        } catch (MessagingException e) {
            e.printStackTrace();
            return "Error sending emails: " + e.getMessage();  // Error message
        }
    }

    @Override
    protected void onPostExecute(String result) {
        super.onPostExecute(result);
        // Display result message (success or error)
        Toast.makeText(context, result, Toast.LENGTH_LONG).show();
    }
}