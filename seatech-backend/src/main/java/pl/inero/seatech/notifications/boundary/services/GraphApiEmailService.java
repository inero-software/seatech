package pl.inero.seatech.notifications.boundary.services;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.microsoft.graph.models.BodyType;
import com.microsoft.graph.models.EmailAddress;
import com.microsoft.graph.models.ItemBody;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.Recipient;
import com.microsoft.graph.models.UserSendMailParameterSet;
import com.microsoft.graph.requests.GraphServiceClient;

import lombok.extern.java.Log;
import okhttp3.Request;

@Service
@Log
public class GraphApiEmailService {

    private final GraphServiceClient<Request> mailClient;

    public GraphApiEmailService(@Autowired(required = false) GraphServiceClient<Request> mailClient) {
        this.mailClient = mailClient;
    }

    public void sendEmail(String sender, String recipient, String subject, String content) {
        sendEmail(sender, List.of(recipient), subject, content);
    }

    public void sendEmail(String sender, List<String> recipients, String subject, String content) {
        try {
            Message message = buildMessage(recipients, subject, content);
            sendMessage(sender, message);
        } catch (Exception e) {
            log.warning("Error while sending email: " + e.getMessage());
        }
    }

    private Message buildMessage(List<String> recipients, String subject, String content) {
        Message message = new Message();
        message.subject = subject;

        ItemBody body = new ItemBody();
        body.contentType = BodyType.HTML;
        body.content = content;
        message.body = body;
        message.toRecipients = buildRecipients(recipients);
        return message;
    }

    private void sendMessage(String sender, Message message) throws Exception {
        mailClient.users(sender)
                .sendMail(UserSendMailParameterSet.newBuilder()
                        .withMessage(message)
                        .build())
                .buildRequest()
                .post();
    }

    @NotNull
    private static List<Recipient> buildRecipients(List<String> recipients) {
        return recipients.stream()
                .map(GraphApiEmailService::buildRecipient)
                .toList();
    }

    @NotNull
    private static Recipient buildRecipient(String email) {
        Recipient recipient = new Recipient();
        EmailAddress emailAddress = new EmailAddress();
        emailAddress.address = email;
        recipient.emailAddress = emailAddress;
        return recipient;
    }
}
