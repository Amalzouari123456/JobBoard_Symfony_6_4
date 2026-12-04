package tn.esprit.job.service;

import org.springframework.stereotype.Service;
import tn.esprit.job.entity.Job;
import tn.esprit.job.producer.JobProducer;
import tn.esprit.job.repository.JobRepository;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobProducer jobProducer;

    public JobService(JobRepository jobRepository, JobProducer jobProducer) {
        this.jobRepository = jobRepository;
        this.jobProducer = jobProducer;
    }

    public Job create(Job job) {
        // 1. Sauvegarde en MySQL
        Job savedJob = jobRepository.save(job);

        // 2. Construction d'un message simple
        //    (dans ce projet, le nom du Job est le champ "title")
        String message = "Nouvelle offre disponible : " + savedJob.getTitle();

        // 3. Publication asynchrone dans RabbitMQ
        jobProducer.envoyerNotification(message);

        // 4. Reponse REST habituelle
        return savedJob;
    }
}
