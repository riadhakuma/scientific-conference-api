# modelisation.md — Modélisation des données et structure du projet (alignée TPs)

Ce document modélise le projet en prolongeant directement les concepts et le style vus dans `TP4&5.pdf` (`Soumission`, `DetailsSoumission` `@OneToOne`, `Role`, H2 `conferencedb`, `CommandLineRunner`) et `Spring boot - Controller.pdf` (`UserApp`, `AuthenticationProvider`, `ResponseEntity`). **Aucun code source n'est écrit ici** : ce document sert de blueprint pour l'implémentation par l'équipe.

---

## 1. Modèle Conceptuel — Diagramme de classes UML

```mermaid
classDiagram
    direction LR

    class UserApp {
        +Long id
        +String nom
        +String prenom
        +String email
        +String password
        +String infos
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

    class Soumission {
        +Long id
        +String titre
        +String resume
        +String pdfFileName
        +String pdfStoragePath
        +SoumissionStatut statut
    }

    class DetailsSoumission {
        +Long id
        +LocalDateTime dateDeSoumission
        +LocalDateTime dateDeModification
    }

    class SoumissionAuteur {
        +Long id
        +Integer ordreAuteur
    }

    class AffectationEvaluation {
        +Long id
        +AffectationStatut statut
        +LocalDateTime dateAffectation
    }

    class Evaluation {
        +Long id
        +Double note
        +String commentaires
        +AvisEvaluation avis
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

    class SoumissionStatut {
        <<enumeration>>
        SOUMISE
        EN_EVALUATION
        ACCEPTEE
        REJETEE
        A_REVISER
    }

    class AffectationStatut {
        <<enumeration>>
        ASSIGNEE
        TERMINEE
    }

    class AvisEvaluation {
        <<enumeration>>
        ACCEPTATION
        REJET
        REVISION
    }

    UserApp "1" --> "0..*" Conference : crée (createur)
    UserApp "1" --> "0..*" UserConferenceRole : détient
    Conference "1" --> "1..*" UserConferenceRole : définit rôles

    Conference "1" --> "0..*" Soumission : regroupe
    UserApp "1" --> "0..*" Soumission : soumet (soumisPar)

    Soumission "1" <--> "1" DetailsSoumission : @OneToOne (TP4&5)

    Soumission "1" --> "1..*" SoumissionAuteur : a pour auteurs
    UserApp "1" --> "0..*" SoumissionAuteur : co-écrit

    Soumission "1" --> "0..*" AffectationEvaluation : est affectée via
    UserApp "1" --> "0..*" AffectationEvaluation : évalue (evaluateur)
    UserApp "1" --> "0..*" AffectationEvaluation : affecte (affectePar)

    AffectationEvaluation "1" --> "0..1" Evaluation : donne lieu à
```

### Justification des choix de conception (en lien direct avec les TPs)

1. **`UserApp` (issu de `Spring boot - Controller`)** :
   - Évite le mot-clé réservé SQL `USER` dans H2 (`jdbc:h2:mem:conferencedb`) et PostgreSQL.
   - Reprend les champs du cours (`id`, `email` avec `@Column(unique = true)`, `password`) enrichis de `nom`, `prenom`, `infos` (vu sur `Auteur` dans `TP4&5`).
2. **Évolution de `Role` (`TP4&5`) vers `UserConferenceRole`** :
   - Dans `TP4&5`, `Auteur` et `Role` étaient reliés par un `@ManyToMany` global.
   - Le projet imposant des **rôles contextuels par conférence** avec cumul autorisé, l'entité associative `UserConferenceRole` porte `(user_app_id, conference_id, role)` avec une contrainte `UNIQUE(user_app_id, conference_id, role)`.
3. **Relation `@OneToOne` `Soumission` <-> `DetailsSoumission` (reprise directe de `TP4&5`)** :
   - Conserve exactement la relation un-à-un vue dans `TP4&5` (`@OneToOne(cascade = CascadeType.ALL)` côté `Soumission`, `mappedBy = "detailsSoumission"` côté `DetailsSoumission`), mais typée proprement en `LocalDateTime` au lieu de `String`.
4. **Entité associative `SoumissionAuteur`** :
   - Permet de gérer plusieurs co-auteurs ordonnés (`ordreAuteur`) sur une `Soumission` et rend la vérification du conflit d'intérêt immédiate (`existsBySoumissionIdAndAuteurId`).
5. **Séparation `AffectationEvaluation` (`1`) -> `Evaluation` (`0..1`)** :
   - L'éditeur crée une `AffectationEvaluation` avant que l'évaluateur ne soumette son `Evaluation`, évitant des colonnes `note`/`avis` nulles dans la base.

---

## 2. Modèle Logique de Données (MLD / Schéma relationnel H2 `conferencedb`)

```mermaid
erDiagram
    USER_APP {
        bigint id PK
        varchar nom
        varchar prenom
        varchar email UK
        varchar password
        varchar infos
        timestamp created_at
    }

    CONFERENCE {
        bigint id PK
        varchar titre
        varchar thematique
        date date_debut
        date date_fin
        varchar etat
        bigint createur_id FK
        timestamp created_at
    }

    USER_CONFERENCE_ROLE {
        bigint id PK
        bigint user_app_id FK
        bigint conference_id FK
        varchar role
        timestamp assigned_at
    }

    DETAILS_SOUMISSION {
        bigint id PK
        timestamp date_de_soumission
        timestamp date_de_modification
    }

    SOUMISSION {
        bigint id PK
        varchar titre
        text resume
        varchar pdf_file_name
        varchar pdf_storage_path
        varchar statut
        bigint conference_id FK
        bigint soumis_par_id FK
        bigint details_soumission_id FK
    }

    SOUMISSION_AUTEUR {
        bigint id PK
        bigint soumission_id FK
        bigint auteur_id FK
        int ordre_auteur
    }

    AFFECTATION_EVALUATION {
        bigint id PK
        bigint soumission_id FK
        bigint evaluateur_id FK
        bigint affecte_par_id FK
        varchar statut
        timestamp date_affectation
    }

    EVALUATION {
        bigint id PK
        bigint affectation_id FK
        double note
        text commentaires
        varchar avis
        timestamp date_evaluation
    }

    USER_APP ||--o{ CONFERENCE : "createur_id"
    USER_APP ||--o{ USER_CONFERENCE_ROLE : "user_app_id"
    CONFERENCE ||--o{ USER_CONFERENCE_ROLE : "conference_id"
    CONFERENCE ||--o{ SOUMISSION : "conference_id"
    USER_APP ||--o{ SOUMISSION : "soumis_par_id"
    DETAILS_SOUMISSION ||--|| SOUMISSION : "details_soumission_id"
    SOUMISSION ||--|{ SOUMISSION_AUTEUR : "soumission_id"
    USER_APP ||--o{ SOUMISSION_AUTEUR : "auteur_id"
    SOUMISSION ||--o{ AFFECTATION_EVALUATION : "soumission_id"
    USER_APP ||--o{ AFFECTATION_EVALUATION : "evaluateur_id"
    USER_APP ||--o{ AFFECTATION_EVALUATION : "affecte_par_id"
    AFFECTATION_EVALUATION ||--o| EVALUATION : "affectation_id"
```

### Contraintes d'intégrité SQL à déclarer en JPA

| Table | Contrainte d'unicité | Raison |
| :--- | :--- | :--- |
| `user_app` | `UNIQUE(email)` | Un email identifie un seul compte (`@Column(unique = true)` du TP) |
| `user_conference_role` | `UNIQUE(user_app_id, conference_id, role)` | Cumul de rôles autorisé, pas de doublon du même rôle |
| `soumission` | `UNIQUE(details_soumission_id)` | Relation `@OneToOne` stricte avec `DetailsSoumission` |
| `soumission_auteur` | `UNIQUE(soumission_id, auteur_id)` | Un auteur n'est listé qu'une fois par soumission |
| `affectation_evaluation` | `UNIQUE(soumission_id, evaluateur_id)` | Un évaluateur n'est affecté qu'une fois à une soumission |
| `evaluation` | `UNIQUE(affectation_id)` | Une seule évaluation par affectation |

---

## 3. Architecture applicative en couches (Socle TP + Valorisation)

```mermaid
flowchart TD
    Client["Client REST (Postman / Swagger UI)"] --> Security["Couche Security [Valorisation] (AuthenticationProvider sur UserApp + JWT)"]
    Security --> Controller["Couche Controller [Socle TP] (@RestController + ResponseEntity + @Valid)"]
    Controller --> DTO["DTOs & Mappers [Valorisation] (Pas d'entité brute ni de password exposé)"]
    Controller --> Service["Couche Service [Socle TP] (@Service, Logique métier, Règles COI & Rôles)"]
    Service --> Guard["ConferenceRoleGuard [Valorisation] (Vérification rôles contextuels)"]
    Service --> Storage["FileStorageService [Valorisation] (Upload / Download PDF sécurisé)"]
    Service --> Repo["Couche Repository [Socle TP] (@Repository, JpaRepository / CrudRepository)"]
    Repo --> Entity["Couche Entity [Socle TP] (@Entity, JPA Relations, Lombok)"]
    Entity --> DB[("Base H2 (jdbc:h2:mem:conferencedb) / PostgreSQL / MySQL")]
    Seeder["DataSeeder [TP4&5] (CommandLineRunner profil dev)"] --> Repo
    Controller -.-> ExHandler["GlobalExceptionHandler [Valorisation] (@RestControllerAdvice)"]
    Service -.-> ExHandler
```

---

## 4. Diagrammes d'états (Cycles de vie)

### 4.1. Cycle de vie d'une `Conference` (`ConferenceState`)

```mermaid
stateDiagram-v2
    [*] --> OUVERTE_AUX_SOUMISSIONS : Création par un Éditeur
    OUVERTE_AUX_SOUMISSIONS --> EN_EVALUATION : Fin des soumissions
    EN_EVALUATION --> FERMEE : Fin des évaluations
    FERMEE --> TERMINEE : Décisions publiées
    OUVERTE_AUX_SOUMISSIONS --> FERMEE : Fermeture anticipée
    TERMINEE --> [*]
```

### 4.2. Cycle de vie d'une `Soumission` (`SoumissionStatut`)

```mermaid
stateDiagram-v2
    [*] --> SOUMISE : Dépôt par un Auteur
    SOUMISE --> EN_EVALUATION : 1re affectation d'un Évaluateur
    EN_EVALUATION --> ACCEPTEE : Décision de l'Éditeur
    EN_EVALUATION --> REJETEE : Décision de l'Éditeur
    EN_EVALUATION --> A_REVISER : Décision de l'Éditeur
    A_REVISER --> EN_EVALUATION : Révision déposée
    ACCEPTEE --> [*]
    REJETEE --> [*]
```

---

## 5. Diagrammes de séquence des flux critiques

### 5.1. Affectation d'un évaluateur avec contrôle du conflit d'intérêt (COI)

```mermaid
sequenceDiagram
    actor Editeur
    participant Ctrl as AffectationController
    participant Svc as AffectationEvaluationService
    participant Guard as ConferenceRoleGuard
    participant AutRepo as SoumissionAuteurRepository
    participant AffRepo as AffectationEvaluationRepository

    Editeur->>Ctrl: POST /api/soumissions/{subId}/affectations (evaluateurId)
    Ctrl->>Svc: assignEvaluateur(subId, evaluateurId, currentUser)
    Svc->>Guard: requireRole(currentUser.id, conferenceId, EDITEUR)
    Guard-->>Svc: OK (sinon 403)
    Svc->>Guard: requireRole(evaluateurId, conferenceId, EVALUATEUR)
    Guard-->>Svc: OK (sinon 400)
    Svc->>AutRepo: existsBySoumissionIdAndAuteurId(subId, evaluateurId)
    alt L'évaluateur est un des auteurs de la soumission
        AutRepo-->>Svc: true
        Svc-->>Ctrl: throw ConflictOfInterestException
        Ctrl-->>Editeur: 409 Conflict (Conflit d'intérêt détecté)
    else Pas de conflit d'intérêt
        AutRepo-->>Svc: false
        Svc->>AffRepo: save(AffectationEvaluation)
        AffRepo-->>Svc: savedAffectation
        Svc-->>Ctrl: AffectationResponse
        Ctrl-->>Editeur: 201 Created
    end
```

### 5.2. Soumission d'une `Evaluation`

```mermaid
sequenceDiagram
    actor Evaluateur
    participant Ctrl as EvaluationController
    participant Svc as EvaluationService
    participant AffRepo as AffectationEvaluationRepository
    participant AutRepo as SoumissionAuteurRepository
    participant EvalRepo as EvaluationRepository

    Evaluateur->>Ctrl: POST /api/soumissions/{subId}/evaluations (note, commentaires, avis)
    Ctrl->>Svc: submitEvaluation(subId, request, currentUser)
    Svc->>AffRepo: findBySoumissionIdAndEvaluateurId(subId, currentUser.id)
    AffRepo-->>Svc: affectation (sinon 403 Non affecté)
    Svc->>AutRepo: existsBySoumissionIdAndAuteurId(subId, currentUser.id)
    AutRepo-->>Svc: false (double vérification COI)
    Svc->>EvalRepo: existsByAffectationId(affectation.id)
    EvalRepo-->>Svc: false (sinon 409 Déjà évaluée)
    Svc->>EvalRepo: save(Evaluation)
    Svc->>AffRepo: update statut = TERMINEE
    Svc-->>Ctrl: EvaluationResponse
    Ctrl-->>Evaluateur: 201 Created
```

---

## 6. Modélisation de la structure cible du projet Spring Boot

> **Note** : Arborescence cible que l'équipe implémentera sur ses branches. Les propriétaires de chaque fichier/dossier sont indiqués entre crochets.

```text
scientific-conference-api/
├── README.md
├── agent.md
├── specs.md
├── modelisation.md
├── .gitignore
├── pom.xml                                        # [riadh] Spring Web, Data JPA, Validation, Security, Lombok, H2, PostgreSQL/MySQL, springdoc-openapi
├── docs/                                          # [sifou + tous] Rapport final, diagrammes UML/MCD, slides soutenance
├── postman/                                       # [sifou] Collection Postman JSON + environnement local
└── src/
    ├── main/
    │   ├── java/com/conference/api/
    │   │   ├── ScientificConferenceApiApplication.java   # [riadh] Point d'entrée Spring Boot
    │   │   ├── config/
    │   │   │   ├── OpenApiConfig.java                    # [riadh] Swagger UI (/swagger-ui.html)
    │   │   │   ├── StorageProperties.java                # [moh] Dossier upload PDF configurable
    │   │   │   └── DataSeeder.java                       # [sifou] CommandLineRunner (@Profile("dev")) — style TP4&5 slide 6
    │   │   ├── security/                                 # [riadh] Aligné sur "AuthenticationProvider" du cours
    │   │   │   ├── SecurityConfig.java                   # AuthenticationProvider (DaoAuthenticationProvider + BCrypt) & FilterChain
    │   │   │   ├── CustomUserDetailsService.java         # Chargement de UserApp par email
    │   │   │   ├── JwtService.java                       # Génération / validation JWT
    │   │   │   ├── JwtAuthenticationFilter.java          # Filtre JWT par requête
    │   │   │   └── ConferenceRoleGuard.java              # Vérification des rôles contextuels (userApp, conference, role)
    │   │   ├── exception/                                # [riadh]
    │   │   │   ├── GlobalExceptionHandler.java           # @RestControllerAdvice
    │   │   │   ├── ErrorResponse.java                    # Réponse JSON d'erreur uniforme
    │   │   │   ├── ResourceNotFoundException.java        # 404
    │   │   │   ├── BusinessRuleException.java            # 400 / 409
    │   │   │   ├── ConflictOfInterestException.java      # 409 (Règle COI)
    │   │   │   ├── DuplicateResourceException.java       # 409
    │   │   │   └── UnauthorizedActionException.java      # 403
    │   │   ├── entity/
    │   │   │   ├── enums/
    │   │   │   │   ├── RoleType.java                     # [moncef] EDITEUR, AUTEUR, EVALUATEUR
    │   │   │   │   ├── ConferenceState.java              # [moncef] OUVERTE_AUX_SOUMISSIONS, EN_EVALUATION, FERMEE, TERMINEE
    │   │   │   │   ├── SoumissionStatut.java             # [moh] SOUMISE, EN_EVALUATION, ACCEPTEE, REJETEE, A_REVISER
    │   │   │   │   ├── AffectationStatut.java            # [youcef] ASSIGNEE, TERMINEE
    │   │   │   │   └── AvisEvaluation.java               # [youcef] ACCEPTATION, REJET, REVISION
    │   │   │   ├── UserApp.java                          # [riadh] (nom exact du TP Controller)
    │   │   │   ├── Conference.java                       # [moncef]
    │   │   │   ├── UserConferenceRole.java               # [moncef]
    │   │   │   ├── Soumission.java                       # [moh] (nom exact du TP4&5)
    │   │   │   ├── DetailsSoumission.java                # [moh] (@OneToOne repris du TP4&5)
    │   │   │   ├── SoumissionAuteur.java                 # [moh]
    │   │   │   ├── AffectationEvaluation.java            # [youcef]
    │   │   │   └── Evaluation.java                       # [youcef]
    │   │   ├── repository/
    │   │   │   ├── UserAppRepository.java                # [riadh] (nom exact du TP Controller)
    │   │   │   ├── ConferenceRepository.java             # [moncef]
    │   │   │   ├── UserConferenceRoleRepository.java     # [moncef]
    │   │   │   ├── SoumissionRepository.java             # [moh] (nom exact du TP4&5)
    │   │   │   ├── DetailsSoumissionRepository.java      # [moh] (nom exact du TP4&5)
    │   │   │   ├── SoumissionAuteurRepository.java       # [moh]
    │   │   │   ├── AffectationEvaluationRepository.java  # [youcef]
    │   │   │   └── EvaluationRepository.java             # [youcef]
    │   │   ├── dto/
    │   │   │   ├── auth/                                 # [riadh] RegisterRequest, LoginRequest, AuthResponse, UserAppResponse
    │   │   │   ├── conference/                           # [moncef] ConferenceRequest, ConferenceResponse, RoleAssignmentRequest, RoleResponse
    │   │   │   ├── soumission/                           # [moh] SoumissionRequest, SoumissionResponse, DetailsSoumissionResponse, AuteurSummaryResponse
    │   │   │   ├── evaluation/                           # [youcef] AffectationRequest, AffectationResponse, EvaluationRequest, EvaluationResponse, DecisionRequest
    │   │   │   └── stats/                                # [sifou] ConferenceStatsResponse
    │   │   ├── mapper/
    │   │   │   ├── UserAppMapper.java                    # [riadh]
    │   │   │   ├── ConferenceMapper.java                 # [moncef]
    │   │   │   ├── SoumissionMapper.java                 # [moh]
    │   │   │   └── EvaluationMapper.java                 # [youcef]
    │   │   ├── service/
    │   │   │   ├── AuthService.java                      # [riadh]
    │   │   │   ├── UserAppService.java                   # [riadh] (nom exact du TP Controller)
    │   │   │   ├── ConferenceService.java                # [moncef]
    │   │   │   ├── ConferenceRoleService.java            # [moncef]
    │   │   │   ├── FileStorageService.java               # [moh]
    │   │   │   ├── SoumissionService.java                # [moh]
    │   │   │   ├── AffectationEvaluationService.java     # [youcef]
    │   │   │   ├── EvaluationService.java                # [youcef]
    │   │   │   └── ConferenceStatsService.java           # [sifou]
    │   │   └── controller/
    │   │       ├── AuthController.java                   # [riadh]
    │   │       ├── UserAppController.java                # [riadh] (style AppUserController du TP)
    │   │       ├── ConferenceController.java             # [moncef]
    │   │       ├── ConferenceRoleController.java         # [moncef]
    │   │       ├── SoumissionController.java             # [moh]
    │   │       ├── AffectationController.java            # [youcef]
    │   │       ├── EvaluationController.java             # [youcef]
    │   │       └── ConferenceStatsController.java        # [sifou]
    │   └── resources/
    │       ├── application.properties (ou .yml)          # [riadh] H2 jdbc:h2:mem:conferencedb + h2-console activée (TP4&5)
    │       └── application-prod.properties (ou .yml)     # [riadh] Profil optionnel MySQL / PostgreSQL
    └── test/
        ├── java/com/conference/api/
        │   └── integration/
        │       ├── AuthAndUserAppIntegrationTest.java    # [riadh]
        │       ├── ConferenceAndRoleIntegrationTest.java # [moncef]
        │       ├── SoumissionIntegrationTest.java        # [moh]
        │       ├── EvaluationAndCoiIntegrationTest.java  # [youcef]
        │       └── FullWorkflowE2EIntegrationTest.java   # [sifou]
        └── resources/
            └── application-test.properties (ou .yml)     # [riadh] H2 mémoire isolée pour les tests
```

---

## 7. Points d'intégration entre les 5 modules

| Fournisseur | Consommateur(s) | Contrat partagé |
| :--- | :--- | :--- |
| `riadh` | Tous | `UserApp`, `UserAppRepository`, `ConferenceRoleGuard`, exceptions globales (`ConflictOfInterestException`, `BusinessRuleException`, `ResourceNotFoundException`, `UnauthorizedActionException`) |
| `moncef` | `moh`, `youcef`, `sifou` | `Conference`, `ConferenceState`, `RoleType`, `UserConferenceRoleRepository.existsByUserAppIdAndConferenceIdAndRole(...)` |
| `moh` | `youcef`, `sifou` | `Soumission`, `DetailsSoumission`, `SoumissionStatut`, `SoumissionAuteurRepository.existsBySoumissionIdAndAuteurId(soumissionId, userAppId)` *(règle COI)* |
| `youcef` | `sifou` | `AffectationEvaluation`, `Evaluation`, requêtes d'agrégation pour `ConferenceStatsService` |
