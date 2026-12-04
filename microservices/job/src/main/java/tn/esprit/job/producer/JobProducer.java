package tn.esprit.job.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

// Producteur : publie un message texte dans la queue "jobQueue" de RabbitMQ
@Service
public class JobProducer {

    private final RabbitTemplate rabbitTemplate;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        // exchange par defaut : la routing key "jobQueue" designe directement la queue
        rabbitTemplate.convertAndSend("jobQueue", message);
        System.out.println("Notification envoyee a RabbitMQ : " + message);
    }
}
