package tn.esprit.candidat.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Declare la queue "jobQueue" dans RabbitMQ au demarrage de Candidat.
// => demarrer Candidat AVANT Job, pour que la queue existe quand Job publie.
@Configuration
public class RabbitMQConfig {

    public static final String JOB_QUEUE = "jobQueue";

    @Bean
    public Queue jobQueue() {
        // true = queue durable : sa definition survit au redemarrage du broker
        return new Queue(JOB_QUEUE, true);
    }
}
