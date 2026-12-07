# HelpDesk — Gestion des incidents informatiques

Projet final du module **Validation & Test Logiciel** (Info5 UPF 2026-2027).

HelpDesk est une API REST qui permet de créer, suivre et résoudre des tickets de support technique.
Chaque ticket a une priorité (Basse, Moyenne, Haute, Critique) et un statut, et il est assigné à un
technicien selon sa disponibilité et sa spécialité. Les commentaires et l'historique complet de
chaque incident sont conservés.

L'objectif principal du projet est l'automatisation des tests au cœur d'une chaîne CI/CD
(Shift-Left Testing) : aucun code n'est fusionné ni déployé sans passer les tests unitaires,
les tests d'intégration, les tests d'API et les contrôles de qualité et de sécurité.

## Stack
- **Backend** : Java 21, Spring Boot 3.5, Spring Data JPA, PostgreSQL 16, OpenAPI/Swagger, Actuator
- **Frontend** (facultatif) : React 19, TypeScript, Vite
- **Tests** : JUnit 5, Mockito, AssertJ, Testcontainers, MockMvc, Postman/Newman
- **Qualité** : JaCoCo (couverture ≥ 70 % sur les services, bloquante), Checkstyle/SonarQube, Trivy
- **DevOps** : Git (main / develop / feature), GitHub Actions, Docker multi-stage, Docker Compose, Kubernetes (Minikube)

## Modèle de données

| Entité | Relations |
|---|---|
| `Technicien` (nom, email unique, spécialité, disponible) | 1 → N `Ticket` |
| `Ticket` (titre, description, priorité, statut, catégorie, demandeur, dates) | N → 1 `Technicien`, 1 → N `Commentaire`, 1 → N `HistoriqueTicket` |
| `Commentaire` (auteur, contenu, date) | N → 1 `Ticket` |
| `HistoriqueTicket` (action, ancienne / nouvelle valeur, date) | N → 1 `Ticket` |

## Règles métier

| # | Règle | Code HTTP si violée |
|---|---|---|
| R1 | Un ticket est créé au statut `OUVERT` | — |
| R2 | Transitions autorisées : `OUVERT→EN_COURS`, `EN_COURS→EN_ATTENTE/RESOLU`, `EN_ATTENTE→EN_COURS`, `RESOLU→FERME/EN_COURS` | 409 |
| R3 | Un ticket doit être assigné avant de passer `EN_COURS` | 409 |
| R4 | Passer à `RESOLU` exige un commentaire de résolution (la date de résolution est renseignée) | 400 |
| R5 | Assignation : technicien disponible, spécialité = catégorie du ticket, moins de `MAX_TICKETS_ACTIFS` (5) tickets actifs | 409 |
| R6 | Un ticket `RESOLU`/`FERME` ne peut plus être assigné ; un ticket `FERME` n'est plus modifiable ni commentable | 409 |
| R7 | Un ticket `EN_COURS`/`EN_ATTENTE` ne peut pas être supprimé | 409 |
| R8 | Chaque événement (création, statut, priorité, assignation, commentaire) est tracé dans l'historique | — |
| — | Email du technicien unique ; un technicien avec des tickets actifs ne peut être ni supprimé ni changer de spécialité | 409 |

## API

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/tickets?statut=&priorite=&categorie=&technicienId=&nonAssigne=&q=&page=&size=&sort=` | Recherche multicritère paginée |
| GET / POST | `/api/tickets/{id}` / `/api/tickets` | Consulter / créer |
| PUT / DELETE | `/api/tickets/{id}` | Modifier / supprimer |
| PATCH | `/api/tickets/{id}/statut` | Changer de statut `{statut, commentaire?, auteur?}` |
| PATCH | `/api/tickets/{id}/assignation` | Assigner `{technicienId}` |
| GET | `/api/tickets/{id}/techniciens-eligibles` | Techniciens assignables, du moins chargé au plus chargé |
| GET / POST | `/api/tickets/{id}/commentaires` | Lister / ajouter un commentaire |
| GET | `/api/tickets/{id}/historique` | Historique complet |
| GET / POST / PUT / DELETE | `/api/techniciens[/{id}]?specialite=&disponible=` | CRUD techniciens |
| PATCH | `/api/techniciens/{id}/disponibilite` | `{disponible}` |
| GET | `/api/statistiques` | Indicateurs du tableau de bord |

Documentation interactive : <http://localhost:8080/swagger-ui/index.html> — Santé : <http://localhost:8080/actuator/health>

## Lancer le projet en local

Prérequis : JDK 21, Docker, Node 20+.

```bash
# 1. Base de données PostgreSQL (port hôte 5433)
cp .env.example .env            # puis définir POSTGRES_PASSWORD
docker compose up -d --wait

# 2. Backend (http://localhost:8080) — un jeu de données de démo est chargé si la base est vide
DB_PASSWORD=<mot de passe du .env> ./mvnw spring-boot:run

# 3. Frontend (http://localhost:5173) — /api est redirigé vers le backend
cd frontend && npm install && npm run dev
```

Variables d'environnement du backend : `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`,
`DDL_AUTO`, `MAX_TICKETS_ACTIFS`, `DEMO_DATA` (voir `src/main/resources/application.yml`).

## Tests

```bash
./mvnw verify          # tests unitaires + rapport JaCoCo + Quality Gate (≥ 70 % sur ma.upf.helpdesk.service)
open target/site/jacoco/index.html
```

## Incidents rencontrés

| Symptôme | Cause | Résolution |
|---|---|---|
| Au démarrage : `FATAL: role "helpdesk" does not exist` | Un PostgreSQL installé localement écoutait déjà sur `localhost:5432` et interceptait les connexions destinées au conteneur | Diagnostic avec `lsof -nP -iTCP:5432 -sTCP:LISTEN` ; le port hôte du conteneur est passé à `5433` |
| Test `fermetureConserveDateResolution` en échec | Le passage `RESOLU → FERME` effaçait la date de résolution | La date n'est effacée que lors d'une réouverture (`RESOLU → EN_COURS`) |


## Diagramme entitée-association 
```mermaid
erDiagram
    TECHNICIEN ||--o{ TICKET : "traite"
    TICKET ||--o{ COMMENTAIRE : "possede"
    TICKET ||--|{ HISTORIQUE_TICKET : "trace"

    TECHNICIEN {
        bigint id PK
        varchar nom
        varchar prenom
        varchar email UK "unique"
        varchar telephone
        enum specialite "RESEAU, MATERIEL, LOGICIEL, SECURITE, MESSAGERIE"
        boolean disponible
    }
    TICKET {
        bigint id PK
        varchar titre "5 a 100 car."
        varchar description
        enum priorite "BASSE, MOYENNE, HAUTE, CRITIQUE"
        enum statut "OUVERT, EN_COURS, EN_ATTENTE, RESOLU, FERME"
        enum categorie
        varchar demandeur "email"
        timestamp dateCreation
        timestamp dateMiseAJour
        timestamp dateResolution
        bigint technicien_id FK "nullable"
    }
    COMMENTAIRE {
        bigint id PK
        varchar auteur
        varchar contenu
        timestamp dateCreation
        bigint ticket_id FK
    }
    HISTORIQUE_TICKET {
        bigint id PK
        enum action
        varchar ancienneValeur
        varchar nouvelleValeur
        timestamp date
        bigint ticket_id FK
    }
```