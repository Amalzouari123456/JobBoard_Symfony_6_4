# Chapitre 2 : Le style d'architecture REST

Workshop 1 : API REST JobBoard (Spring Boot), à partir de `BackEndRestFul_SpringBoot.zip`.

| Dossier | Contenu |
|---|---|
| `awd-monolith/` | Monolithe Spring Boot REST : Candidat, Job, Candidature, Swagger/OpenAPI, tests d'intégration |
| `awd-monolith/database/awd_db.sql` | Script de la base MySQL `awd_db` |
| `docs/` | Rendu du Workshop 1 |

Lancement : importer `awd_db.sql` dans MySQL, puis `cd awd-monolith && mvn spring-boot:run`,
et ouvrir http://localhost:8080/swagger-ui/index.html
