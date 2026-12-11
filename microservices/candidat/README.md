# Microservice Candidat

Microservice Spring Boot (port **8081**, base H2 en mémoire) exposant le CRUD des candidats sur `/api/candidats`.
Il s'enregistre auprès d'Eureka et est accessible via la Gateway (`/candidat/**`).

Versions : Spring Boot 3.5.6, Spring Cloud 2025.0.0, Java 25.

---

## Atelier – Sécurisation d'un microservice avec Keycloak (rôles `user` / `admin`)

Objectif : protéger le microservice Candidat avec Keycloak (OAuth2 Resource Server / JWT)
et autoriser chaque méthode du contrôleur selon le rôle de l'utilisateur.

### 1. Configuration Keycloak

| Élément | Valeur |
|---|---|
| Realm | `JobBoardKeycloack` |
| Client | `candidat-service` (Client authentication **On**, Standard flow, Direct access grants, Service accounts) |
| Root URL | `http://localhost:8081` |
| Rôles du client | `user`, `admin` |
| Utilisateur `ahmed` | rôle client `admin` |
| Utilisateur `amine` | rôle client `user` |

Les utilisateurs ont **Email verified = On**, un mot de passe avec **Temporary = Off** et aucune
*Required user action* (sinon Keycloak renvoie `Account is not fully set up`).

### 2. Dépendances ajoutées (`pom.xml`)

- `spring-boot-starter-security`
- `spring-boot-starter-oauth2-resource-server`
- `spring-security-oauth2-jose`
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`

### 3. `application.properties`

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8080/realms/JobBoardKeycloack
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/JobBoardKeycloack/protocol/openid-connect/certs
```

### 4. `config/SecurityConfig.java`

- `@EnableWebSecurity` + `@EnableMethodSecurity` (active `@PreAuthorize`).
- CSRF désactivé, sessions **STATELESS**.
- Accès libre : `/actuator/**`, `/h2/**`, Swagger (`/swagger-ui/**`, `/v3/api-docs/**`).
- Tout le reste exige un JWT valide.
- Un convertisseur lit les rôles du client dans le token
  (`resource_access.candidat-service.roles`) et les transforme en `ROLE_user` / `ROLE_admin`.

### 5. Autorisation des méthodes (`CandidatController`)

| Méthode | Endpoint | Règle |
|---|---|---|
| GET | `/api/candidats` | `hasAnyRole('user','admin')` |
| GET | `/api/candidats/{id}` | `hasAnyRole('user','admin')` |
| POST | `/api/candidats` | `hasRole('admin')` |
| PUT | `/api/candidats/{id}` | `hasRole('admin')` |
| DELETE | `/api/candidats/{id}` | `hasRole('admin')` |
| GET | `/api/candidats/hello` | authentifié |

### 6. Tests Postman (OAuth 2.0 – Password Credentials)

Configuration du token :

| Champ | Valeur |
|---|---|
| Grant type | Password Credentials |
| Access Token URL | `http://localhost:8080/realms/JobBoardKeycloack/protocol/openid-connect/token` |
| Client ID | `candidat-service` |
| Client Secret | onglet *Credentials* du client (ne pas le publier) |
| Username / Password | `ahmed` ou `amine` |
| Client Authentication | Send as Basic Auth header |

Résultats obtenus :

| Cas | Requête | Résultat |
|---|---|---|
| Sans token | `GET /api/candidats` | **401 Unauthorized** |
| ahmed (admin) | `GET /api/candidats` | **200 OK** |
| ahmed (admin) | `POST /api/candidats` | **200 OK** (candidat créé) |
| amine (user) | `GET /api/candidats` | **200 OK** |
| amine (user) | `POST /api/candidats` | **403 Forbidden** |

### 7. Problèmes rencontrés

- **Case « Service accounts roles » grisée** : il faut d'abord activer *Client authentication*.
- **Client créé dans le realm `master`** : le supprimer et le recréer dans `JobBoardKeycloack`.
- **`UPDATE_PASSWORD` resté sur l'utilisateur** (mot de passe défini avec Temporary = On) :
  retirer l'action dans *Details → Required user actions* puis **Save**.
- **Appel via la Gateway** : un token *client credentials* du client `gateway` ne contient pas les
  rôles de `candidat-service` → Candidat répond **403**. Utiliser un token utilisateur de `candidat-service`.

### Ordre de démarrage

Keycloak (8080) → Eureka (8761) → Candidat (8081) → Gateway (8085). Le script
`microservices/start-all.ps1` démarre maintenant aussi Keycloak (JDK 27 via `JAVA_HOME`).

---

## Atelier – Dockerisation du microservice Candidat (Docker Hub + KillerCoda)

Objectif : construire une image Docker de Candidat, l'exécuter en local, la publier sur
Docker Hub, puis la tester sur une machine cloud (KillerCoda).

### 1. Installation (Windows)

- `wsl --install --no-distribution` (PowerShell **64 bits** en administrateur ; la version x86 ne trouve pas `wsl`).
- `winget install -e --id Docker.DockerDesktop`, puis redémarrage.
- Si Docker Desktop affiche « Virtual Machine Platform is not enabled » :
  `Enable-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform -All`, puis redémarrage.
- Vérification : `docker --version` puis `docker run hello-world` → « Hello from Docker! ».

### 2. Dockerfile

```dockerfile
FROM eclipse-temurin:25-jre
EXPOSE 8081
ADD target/candidat-0.0.1-SNAPSHOT.jar candidat.jar
ENTRYPOINT ["java", "-jar", "candidat.jar"]
```

| Instruction | Rôle |
|---|---|
| `FROM` | Image de base (JRE Java 25, le projet est compilé en Java 25) |
| `EXPOSE` | Port de l'application (`server.port=8081`) |
| `ADD` | Copie le jar de `target/` dans l'image |
| `ENTRYPOINT` | Commande exécutée au démarrage du conteneur |

### 3. Build et exécution en local

```bash
mvn clean install                       # génère target/candidat-0.0.1-SNAPSHOT.jar
docker build -t demo .                  # image "demo"
docker run -d -p 8083:8081 --name demoContainer \
  -e EUREKA_CLIENT_ENABLED=false \
  -e SPRING_RABBITMQ_HOST=host.docker.internal \
  -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI=http://host.docker.internal:8080/realms/JobBoardKeycloack/protocol/openid-connect/certs \
  demo
```

Dans un conteneur, `localhost` désigne le conteneur lui-même : on joint les services du PC
(RabbitMQ, Keycloak) via `host.docker.internal`. Les variables d'environnement surchargent
`application.properties` sans reconstruire l'image.

Résultats : `http://localhost:8083/actuator/health` → `{"status":"UP"}`,
`http://localhost:8083/api/candidats` sans token → **401**.

### 4. Publication sur Docker Hub

```bash
docker login
docker tag demo amalzouari/candidat:v1.0
docker push amalzouari/candidat:v1.0
```

Le nom doit être de la forme `<username>/<dépôt>:<tag>`, en minuscules.

### 5. Test sur KillerCoda (Playgrounds → Ubuntu)

```bash
docker pull amalzouari/candidat:v1.0
docker run -d -p 8082:8081 --name candidat1 \
  -e EUREKA_CLIENT_ENABLED=false -e MANAGEMENT_HEALTH_RABBIT_ENABLED=false \
  amalzouari/candidat:v1.0
curl http://localhost:8082/actuator/health     # {"status":"UP"}
```

Pas d'Eureka ni de RabbitMQ sur la machine cloud : on désactive le client Eureka et le
health check RabbitMQ. Exposition via le menu *Traffic / Ports* (port 8082) :

| URL | Résultat |
|---|---|
| `/actuator/health` | `{"status":"UP"}` |
| `/swagger-ui.html` | documentation Swagger (serveur = URL KillerCoda) |
| `/` ou `/api/candidats` | **401** (pas de Keycloak : la sécurité reste active dans l'image) |

### Problèmes rencontrés

- `wsl` introuvable : PowerShell **x86** ouvert → utiliser la version 64 bits (ou `C:\Windows\Sysnative\wsl.exe`).
- Console bloquée (« Sélection » dans le titre) : clic dans la fenêtre → touche Échap.
- `docker tag` « requires 2 arguments » : il faut l'image source **et** la cible.
- `Connection reset by peer` sur KillerCoda : Spring Boot pas encore démarré → attendre (`docker logs candidat1`).
