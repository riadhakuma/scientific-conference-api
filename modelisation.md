# modelisation.md — Modélisation des données et structure du projet

Ce document constitue le plan d'architecture et de modélisation complet du projet. **Aucun code source n'est généré ici** : l'équipe implémentera les classes Java en s'appuyant sur ces modèles.

---

## 1. Modèle Conceptuel — Diagramme de classes UML

```mermaid
classDiagram
    direction LR

    class User {
        +Long id
        +String nom
        +String prenom
        +String email
        +String motDePasse
        +String affiliation
        +LocalDateTime createdAt
    }

    class Conference {
        +Long id
        +String titre
        +String thematique
        +LocalDate dateDebut
        +LocalDate dateFin
        +ConferenceState etat
        +LocalDateTime createdAt
    }

    class UserConferenceRole {
        +Long id
        +RoleType role
        +LocalDateTime assignedAt
    }

    class Submission {
        +Long id
        +String titre
        +String resume
        +String pdfFileName
        +String pdfStoragePath
        +SubmissionStatus statut
        +LocalDateTime dateSoumission
    }

    class SubmissionAuthor {
        +Long id
        +Integer authorOrder
    }

    class ReviewAssignment {
        +Long id
        +AssignmentStatus statut
        +LocalDateTime assignedAt
    }

    class Evaluation {
        +Long id
        +Double note
        +String commentaires
        +ReviewOpinion avis
        +LocalDateTime dateEvaluation
    }

    class RoleType {
        <<enumeration>>
        EDITEUR
        AUTEUR
        EVALUATEUR
    }

    class ConferenceState {
        <<enumeration>>
        OUVERTE_AUX_SOUMISSIONS
        EN_EVALUATION
        FERMEE
        TERMINEE
    }

    class SubmissionStatus {
        <<enumeration>>
        SOUMISE
        EN_EVALUATION
        ACCEPTEE
        REJETEE
        A_REVISER
    }

    class AssignmentStatus {
        <<enumeration>>
        ASSIGNEE
        TERMINEE
    }

    class ReviewOpinion {
        <<enumeration>>
        ACCEPTATION
        REJET
        REVISION
    }

    User "1" --> "0..*" Conference : crée (createur)
    User "1" --> "0..*" UserConferenceRole : possède
    Conference "1" --> "1..*" UserConferenceRole : définit rôles

    Conference "1" --> "0..*" Submission : regroupe
    User "1" --> "0..*" Submission : soumet (submittedBy)

    Submission "1" --> "1..*" SubmissionAuthor : a pour auteurs
    User "1" --> "0..*" SubmissionAuthor : co-écrit

    Submission "1" --> "0..*" ReviewAssignment : est affectée via
    User "1" --> "0..*" ReviewAssignment : évalue (evaluator)
    User "1" --> "0..*" ReviewAssignment : affecte (assignedBy)

    ReviewAssignment "1" --> "0..1" Evaluation : donne lieu à
```

### Justification des choix de modélisation clés

1. **Entité associative `UserConferenceRole`** :
   - Résout proprement la relation ternaire `(User, Conference, RoleType)`.
   - Contrainte d'unicité `UNIQUE(user_id, conference_id, role)` : un utilisateur peut cumuler `AUTEUR` + `EVALUATEUR` dans la même conférence tout en interdisant les doublons d'un même rôle.
2. **Entité associative `SubmissionAuthor`** :
   - Permet à une soumission d'avoir **plusieurs co-auteurs** tout en conservant leur ordre (`authorOrder`, ex. 1er auteur, 2e auteur...).
   - Facilite une vérification rapide en base du conflit d'intérêt : `existsBySubmissionIdAndUserId(submissionId, evaluatorId)`.
3. **Séparation `ReviewAssignment` et `Evaluation` (`1` -> `0..1`)** :
   - Une affectation créée par un éditeur existe **avant** que l'évaluateur ne rédige son évaluation.
   - Séparer les deux tables évite des colonnes `note`, `commentaires`, `avis` nulles dans une même table et rend le cycle d'affectation / évaluation parfaitement propre.

---

## 2. Modèle Logique de Données (MLD / Schéma relationnel)

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar nom
        varchar prenom
        varchar email UK
        varchar mot_de_passe
        varchar affiliation
        timestamp created_at
    }

    CONFERENCES {
        bigint id PK
        varchar titre
        varchar thematique
        date date_debut
        date date_fin
        varchar etat
        bigint creator_id FK
        timestamp created_at
    }

    USER_CONFERENCE_ROLES {
        bigint id PK
        bigint user_id FK
        bigint conference_id FK
        varchar role
        timestamp assigned_at
    }

    SUBMISSIONS {
        bigint id PK
        varchar titre
        text resume
        varchar pdf_file_name
        varchar pdf_storage_path
        varchar statut
        bigint conference_id FK
        bigint submitted_by_id FK
        timestamp date_soumission
    }

    SUBMISSION_AUTHORS {
        bigint id PK
        bigint submission_id FK
        bigint user_id FK
        int author_order
    }

    REVIEW_ASSIGNMENTS {
        bigint id PK
        bigint submission_id FK
        bigint evaluator_id FK
        bigint assigned_by_id FK
        varchar statut
        timestamp assigned_at
    }

    EVALUATIONS {
        bigint id PK
        bigint assignment_id FK
        double note
        text commentaires
        varchar avis
        timestamp date_evaluation
    }

    USERS ||--o{ CONFERENCES : "creator_id"
    USERS ||--o{ USER_CONFERENCE_ROLES : "user_id"
    CONFERENCES ||--o{ USER_CONFERENCE_ROLES : "conference_id"
    CONFERENCES ||--o{ SUBMISSIONS : "conference_id"
    USERS ||--o{ SUBMISSIONS : "submitted_by_id"
    SUBMISSIONS ||--|{ SUBMISSION_AUTHORS : "submission_id"
    USERS ||--o{ SUBMISSION_AUTHORS : "user_id"
    SUBMISSIONS ||--o{ REVIEW_ASSIGNMENTS : "submission_id"
    USERS ||--o{ REVIEW_ASSIGNMENTS : "evaluator_id"
    USERS ||--o{ REVIEW_ASSIGNMENTS : "assigned_by_id"
    REVIEW_ASSIGNMENTS ||--o| EVALUATIONS : "assignment_id"
```

### Contraintes d'intégrité SQL à déclarer en JPA

| Table | Contrainte d'unicité / Check | Raison |
| :--- | :--- | :--- |
| `users` | `UNIQUE(email)` | Un email identifie un seul compte |
| `user_conference_roles` | `UNIQUE(user_id, conference_id, role)` | Cumul de rôles autorisé, pas de doublon |
| `submission_authors` | `UNIQUE(submission_id, user_id)` | Un auteur n'apparaît qu'une fois par soumission |
| `review_assignments` | `UNIQUE(submission_id, evaluator_id)` | Un évaluateur n'est affecté qu'une fois à une soumission |
| `evaluations` | `UNIQUE(assignment_id)` | Relation `1..0..1` stricte (une seule évaluation par affectation) |

---

## 3. Architecture applicative en couches

```mermaid
flowchart TD
    Client["Client REST (Postman / Swagger UI / Frontend)"] --> Security["Couche Security (JWT Filter / Auth Context)"]
    Security --> Controller["Couche Controller (@RestController + @Valid)"]
    Controller --> DTO["DTOs (Request / Response) & Mappers"]
    Controller --> Service["Couche Service (Logique métier, @Transactional, Règles COI & Rôles)"]
    Service --> Guard["ConferenceRoleGuard (Vérification des rôles contextuels)"]
    Service --> Storage["FileStorageService (Stockage / Lecture PDF)"]
    Service --> Repo["Couche Repository (Spring Data JPA)"]
    Repo --> Entity["Couche Entity (Modèle JPA)"]
    Entity --> DB[("Base de données (PostgreSQL / MySQL / H2 Test)")]
    Controller -.-> ExHandler["GlobalExceptionHandler (@RestControllerAdvice)"]
    Service -.-> ExHandler
```

---

## 4. Diagrammes d'états (Cycles de vie)

### 4.1. Cycle de vie d'une conférence (`ConferenceState`)

```mermaid
stateDiagram-v2
    [*] --> OUVERTE_AUX_SOUMISSIONS : Création par un Éditeur
    OUVERTE_AUX_SOUMISSIONS --> EN_EVALUATION : Clôture des soumissions
    EN_EVALUATION --> FERMEE : Fin des évaluations
    FERMEE --> TERMINEE : Publication des décisions / Clôture finale
    OUVERTE_AUX_SOUMISSIONS --> FERMEE : Fermeture anticipée
    TERMINEE --> [*]
```

### 4.2. Cycle de vie d'une soumission (`SubmissionStatus`)

```mermaid
stateDiagram-v2
    [*] --> SOUMISE : Soumission par un Auteur
    SOUMISE --> EN_EVALUATION : Première affectation d'un Évaluateur
    EN_EVALUATION --> ACCEPTEE : Décision de l'Éditeur
    EN_EVALUATION --> REJETEE : Décision de l'Éditeur
    EN_EVALUATION --> A_REVISER : Décision de l'Éditeur
    A_REVISER --> EN_EVALUATION : Nouvelle version soumise
    ACCEPTEE --> [*]
    REJETEE --> [*]
```

---

## 5. Diagrammes de séquence des flux critiques

### 5.1. Affectation d'un évaluateur avec contrôle du conflit d'intérêt (COI)

```mermaid
sequenceDiagram
    actor Editeur
    participant Ctrl as ReviewAssignmentController
    participant Svc as ReviewAssignmentService
    participant Guard as ConferenceRoleGuard
    participant SubRepo as SubmissionAuthorRepository
    participant AssignRepo as ReviewAssignmentRepository

    Editeur->>Ctrl: POST /api/submissions/{subId}/assignments (evaluatorId)
    Ctrl->>Svc: assignEvaluator(subId, evaluatorId, currentUser)
    Svc->>Guard: requireRole(currentUser, conferenceId, EDITEUR)
    Guard-->>Svc: OK (sinon 403)
    Svc->>Guard: requireRole(evaluatorId, conferenceId, EVALUATEUR)
    Guard-->>Svc: OK (sinon 400)
    Svc->>SubRepo: existsBySubmissionIdAndUserId(subId, evaluatorId)
    alt L'évaluateur est un des auteurs
        SubRepo-->>Svc: true
        Svc-->>Ctrl: throw ConflictOfInterestException
        Ctrl-->>Editeur: 409 Conflict (Conflit d'intérêt détecté)
    else Pas de conflit d'intérêt
        SubRepo-->>Svc: false
        Svc->>AssignRepo: save(ReviewAssignment)
        AssignRepo-->>Svc: savedAssignment
        Svc-->>Ctrl: AssignmentResponse
        Ctrl-->>Editeur: 201 Created
    end
```

### 5.2. Soumission d'une évaluation par un évaluateur

```mermaid
sequenceDiagram
    actor Evaluateur
    participant Ctrl as EvaluationController
    participant Svc as EvaluationService
    participant AssignRepo as ReviewAssignmentRepository
    participant SubRepo as SubmissionAuthorRepository
    participant EvalRepo as EvaluationRepository

    Evaluateur->>Ctrl: POST /api/submissions/{subId}/evaluations (note, commentaires, avis)
    Ctrl->>Svc: submitEvaluation(subId, request, currentUser)
    Svc->>AssignRepo: findBySubmissionIdAndEvaluatorId(subId, currentUser.id)
    AssignRepo-->>Svc: assignment (sinon 403 Non affecté)
    Svc->>SubRepo: existsBySubmissionIdAndUserId(subId, currentUser.id)
    SubRepo-->>Svc: false (double vérification COI)
    Svc->>EvalRepo: existsByAssignmentId(assignment.id)
    EvalRepo-->>Svc: false (sinon 409 Déjà évaluée)
    Svc->>EvalRepo: save(Evaluation)
    Svc->>AssignRepo: update statut = TERMINEE
    Svc-->>Ctrl: EvaluationResponse
    Ctrl-->>Evaluateur: 201 Created
```

---

## 6. Modélisation de la structure cible du projet Spring Boot

> **Note** : Cette arborescence représente la structure cible que l'équipe créera progressivement sur ses branches. Chaque répertoire/groupe indique le membre propriétaire entre crochets.

```text
scientific-conference-api/
├── README.md
├── agent.md
├── specs.md
├── modelisation.md
├── .gitignore
├── pom.xml                                        # [riadh] Dépendances Maven (Web, JPA, Validation, Security, OpenAPI, DB, Test)
├── docs/                                          # [sifou + tous] Rapport final, exports diagrammes UML/MCD, slides
├── postman/                                       # [sifou] Collection Postman JSON + fichier d'environnement
└── src/
    ├── main/
    │   ├── java/com/conference/api/
    │   │   ├── ScientificConferenceApiApplication.java   # [riadh] Point d'entrée Spring Boot
    │   │   ├── config/                                   # [riadh / sifou]
    │   │   │   ├── OpenApiConfig.java                    # [riadh] Configuration Swagger / OpenAPI
    │   │   │   ├── StorageProperties.java                # [moh] Configuration dossier upload PDF
    │   │   │   └── DataSeeder.java                       # [sifou] Jeu de données démo (@Profile("dev"))
    │   │   ├── security/                                 # [riadh]
    │   │   │   ├── SecurityConfig.java                   # Configuration Spring Security & JWT
    │   │   │   ├── JwtService.java                       # Génération / validation JWT
    │   │   │   ├── JwtAuthenticationFilter.java          # Filtre d'authentification par requête
    │   │   │   └── ConferenceRoleGuard.java              # Garde partagé pour vérifier (user, conf, role)
    │   │   ├── exception/                                # [riadh]
    │   │   │   ├── GlobalExceptionHandler.java           # @RestControllerAdvice centralisé
    │   │   │   ├── ErrorResponse.java                    # Structure uniforme des erreurs JSON
    │   │   │   ├── ResourceNotFoundException.java        # 404
    │   │   │   ├── BusinessRuleException.java            # 400 / 409
    │   │   │   ├── ConflictOfInterestException.java      # 409 (Règle COI)
    │   │   │   ├── DuplicateResourceException.java       # 409
    │   │   │   └── UnauthorizedActionException.java      # 403
    │   │   ├── entity/
    │   │   │   ├── enums/
    │   │   │   │   ├── RoleType.java                     # [moncef] EDITEUR, AUTEUR, EVALUATEUR
    │   │   │   │   ├── ConferenceState.java              # [moncef] OUVERTE_AUX_SOUMISSIONS, EN_EVALUATION, FERMEE, TERMINEE
    │   │   │   │   ├── SubmissionStatus.java             # [moh] SOUMISE, EN_EVALUATION, ACCEPTEE, REJETEE, A_REVISER
    │   │   │   │   ├── AssignmentStatus.java             # [youcef] ASSIGNEE, TERMINEE
    │   │   │   │   └── ReviewOpinion.java                # [youcef] ACCEPTATION, REJET, REVISION
    │   │   │   ├── User.java                             # [riadh]
    │   │   │   ├── Conference.java                       # [moncef]
    │   │   │   ├── UserConferenceRole.java               # [moncef]
    │   │   │   ├── Submission.java                       # [moh]
    │   │   │   ├── SubmissionAuthor.java                 # [moh]
    │   │   │   ├── ReviewAssignment.java                 # [youcef]
    │   │   │   └── Evaluation.java                       # [youcef]
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java                   # [riadh]
    │   │   │   ├── ConferenceRepository.java             # [moncef]
    │   │   │   ├── UserConferenceRoleRepository.java     # [moncef]
    │   │   │   ├── SubmissionRepository.java             # [moh]
    │   │   │   ├── SubmissionAuthorRepository.java       # [moh]
    │   │   │   ├── ReviewAssignmentRepository.java       # [youcef]
    │   │   │   └── EvaluationRepository.java             # [youcef]
    │   │   ├── dto/
    │   │   │   ├── auth/                                 # [riadh] RegisterRequest, LoginRequest, AuthResponse, UserResponse
    │   │   │   ├── conference/                           # [moncef] ConferenceRequest, ConferenceResponse, RoleAssignmentRequest, RoleResponse
    │   │   │   ├── submission/                           # [moh] SubmissionRequest, SubmissionResponse, AuthorSummaryResponse
    │   │   │   ├── review/                               # [youcef] AssignmentRequest, AssignmentResponse, EvaluationRequest, EvaluationResponse, DecisionRequest
    │   │   │   └── stats/                                # [sifou] ConferenceStatsResponse
    │   │   ├── mapper/
    │   │   │   ├── UserMapper.java                       # [riadh]
    │   │   │   ├── ConferenceMapper.java                 # [moncef]
    │   │   │   ├── SubmissionMapper.java                 # [moh]
    │   │   │   └── ReviewMapper.java                     # [youcef]
    │   │   ├── service/
    │   │   │   ├── AuthService.java                      # [riadh]
    │   │   │   ├── UserService.java                      # [riadh]
    │   │   │   ├── ConferenceService.java                # [moncef]
    │   │   │   ├── ConferenceRoleService.java            # [moncef]
    │   │   │   ├── FileStorageService.java               # [moh]
    │   │   │   ├── SubmissionService.java                # [moh]
    │   │   │   ├── ReviewAssignmentService.java          # [youcef]
    │   │   │   ├── EvaluationService.java                # [youcef]
    │   │   │   └── ConferenceStatsService.java           # [sifou]
    │   │   └── controller/
    │   │       ├── AuthController.java                   # [riadh]
    │   │       ├── UserController.java                   # [riadh]
    │   │       ├── ConferenceController.java             # [moncef]
    │   │       ├── ConferenceRoleController.java         # [moncef]
    │   │       ├── SubmissionController.java             # [moh]
    │   │       ├── ReviewAssignmentController.java       # [youcef]
    │   │       ├── EvaluationController.java             # [youcef]
    │   │       └── ConferenceStatsController.java        # [sifou]
    │   └── resources/
    │       ├── application.yml                           # [riadh] Config commune + profils
    │       └── application-dev.yml                       # [riadh] Config PostgreSQL / MySQL locale
    └── test/
        ├── java/com/conference/api/
        │   ├── integration/
        │   │   ├── AuthAndUserIntegrationTest.java       # [riadh]
        │   │   ├── ConferenceAndRoleIntegrationTest.java # [moncef]
        │   │   ├── SubmissionIntegrationTest.java        # [moh]
        │   │   ├── ReviewAndCoiIntegrationTest.java      # [youcef]
        │   │   └── FullWorkflowE2EIntegrationTest.java   # [sifou] Scénario complet inter-modules + stats
        └── resources/
            └── application-test.yml                      # [riadh] Config H2 en mémoire pour les tests
```

---

## 7. Points d'intégration entre les 5 modules

Pour éviter tout blocage entre coéquipiers, voici les interfaces clés partagées :

| Fournisseur | Consommateur(s) | Contrat partagé |
| :--- | :--- | :--- |
| `riadh` | Tous | `User` entity, `UserRepository`, `ConferenceRoleGuard`, exceptions globales (`ConflictOfInterestException`, `BusinessRuleException`, `ResourceNotFoundException`, `UnauthorizedActionException`) |
| `moncef` | `moh`, `youcef`, `sifou` | `Conference` entity, `ConferenceState`, `RoleType`, `UserConferenceRoleRepository.existsByUserIdAndConferenceIdAndRole(...)` |
| `moh` | `youcef`, `sifou` | `Submission` entity, `SubmissionStatus`, `SubmissionAuthorRepository.existsBySubmissionIdAndUserId(submissionId, userId)` (utilisé pour la règle COI) |
| `youcef` | `sifou` | `ReviewAssignment`, `Evaluation`, requêtes d'agrégation (`count`, moyenne des notes) pour les statistiques |
