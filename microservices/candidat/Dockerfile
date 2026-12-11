# Image de base : JRE Java 25 (le projet est compile en Java 25)
FROM eclipse-temurin:25-jre

# Port d'execution du microservice Candidat (server.port=8081)
EXPOSE 8081

# Copie du jar genere par "mvn clean install" dans l'image
ADD target/candidat-0.0.1-SNAPSHOT.jar candidat.jar

# Commande executee au demarrage du conteneur
ENTRYPOINT ["java", "-jar", "candidat.jar"]
