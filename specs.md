# specs.md — Spécifications fonctionnelles et techniques

**Projet** : Développement d'une API REST de gestion de conférences scientifiques  
**Framework** : Spring Boot / Spring Data JPA / H2 (`conferencedb`)  
**Année universitaire** : 2026–2027 (Dr Adel Khelifati)  
**Alignement pédagogique** : Construit en continuité directe des TPs du module (`TP4&5` : `Soumission`, `DetailsSoumission`, `Role`, H2 `conferencedb`, `CommandLineRunner` ; `Spring boot - Controller` : `UserApp`, `AuthenticationProvider`, `ResponseEntity`, Postman).

---

## 1. Objectif du projet

Concevoir et développer, avec Spring Boot, une API REST permettant de gérer des conférences scientifiques (`Conference`), leurs utilisateurs (`UserApp`) et rôles contextuels (`UserConferenceRole`), les soumissions d'articles (`Soumission` + `DetailsSoumission` + co-auteurs `SoumissionAuteur` + document PDF) ainsi que les affectations (`AffectationEvaluation`) et évaluations (`Evaluation`). L'API doit assurer la persistance des données, faire respecter les règles métier et être validée par des tests d'intégration et Postman.

---

## 2. Acteurs et rôles contextuels

Contrairement au TP4&5 où `Role` était lié globalement à `Auteur` via un `@ManyToMany`, le projet impose que **les rôles soient gérés dans le contexte de chaque conférence** via l'entité associative `UserConferenceRole`.

| Rôle (`RoleType`) | Responsabilités dans le contexte d'une `Conference` |
| :--- | :--- |
| **`EDITEUR`** | Crée et gère la conférence (titre, thématique, dates, état), gère les rôles des `UserApp` sur sa conférence, affecte les `Soumission` aux évaluateurs, consulte toutes les `Evaluation` et les statistiques de sa conférence. |
| **`AUTEUR`** | Soumet des articles (`Soumission` avec PDF et co-auteurs) à une conférence ouverte aux soumissions, consulte et met à jour ses soumissions tant que la conférence est ouverte. |
| **`EVALUATEUR`** | Consulte les soumissions qui lui ont été affectées et soumet une `Evaluation` (note sur 10, commentaires, avis). |

> **Cumul de rôles** : Un même `UserApp` peut cumuler plusieurs rôles au sein d'une même conférence (ex. `AUTEUR` et `EVALUATEUR` dans C1, et `EDITEUR` dans C2).

---

## 3. Exigences fonctionnelles

### 3.1. Gestion des utilisateurs `UserApp` & Authentification (Module `riadh`)
- **FR-01** : Créer un compte `UserApp` (`nom`, `prenom`, `email` unique, `password` encodé avec BCrypt, `infos` / `affiliation`).
- **FR-02** : Authentifier un `UserApp` via Spring Security (`AuthenticationProvider` + `UserDetailsService` + JWT ou Basic Auth propre) afin d'identifier l'utilisateur connecté sur chaque requête.
- **FR-03** : Lister les `UserApp`, rechercher un utilisateur par `id` ou par `email` (comme dans `AppUserController` du TP) et consulter son propre profil (`/me`) via DTO (sans jamais exposer `password`).

### 3.2. Gestion des conférences & rôles contextuels (Module `moncef`)
- **FR-04** : Créer une `Conference` (`titre`, `thematique`, `dateDebut`, `dateFin`, `etat`). Le `UserApp` créateur obtient automatiquement le rôle `EDITEUR` sur cette conférence.
- **FR-05** : Lister les conférences (avec filtres optionnels `etat`, `thematique`) et consulter une conférence par `id`.
- **FR-06** : Modifier une conférence et faire évoluer son état (`OUVERTE_AUX_SOUMISSIONS`, `EN_EVALUATION`, `FERMEE`, `TERMINEE`).
- **FR-07** : Supprimer une conférence (réservé à un `EDITEUR` de la conférence).
- **FR-08** : Attribuer un ou plusieurs rôles (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) à un `UserApp` pour une `Conference`, lister les rôles d'une conférence ou d'un utilisateur, et révoquer un rôle.

### 3.3. Gestion des soumissions, `DetailsSoumission`, co-auteurs & PDF (Module `moh`)
- **FR-09** : Soumettre un article (`Soumission`) à une conférence comprenant : `titre`, `resume`, le **document PDF**, la **liste ordonnée de ses auteurs** (`SoumissionAuteur`), et ses métadonnées de cycle de vie dans `DetailsSoumission` (`dateDeSoumission`, `dateDeModification` — relation `@OneToOne` inspirée de `TP4&5`).
- **FR-10** : Télécharger le document PDF associé à une soumission (`GET /api/soumissions/{id}/pdf`).
- **FR-11** : Consulter une soumission, lister les soumissions d'une conférence (pour son `EDITEUR`) et lister les soumissions d'un auteur.
- **FR-12** : Modifier une soumission (métadonnées, co-auteurs, remplacement du PDF — met à jour `DetailsSoumission.dateDeModification`) ou la retirer tant que la conférence est ouverte.

### 3.4. Affectations & Évaluations (Module `youcef`)
- **FR-13** : Un `EDITEUR` de la conférence affecte une `Soumission` à un ou plusieurs `UserApp` ayant le rôle `EVALUATEUR` dans cette conférence (`AffectationEvaluation`).
- **FR-14** : Consulter les affectations d'une soumission (éditeur) et les soumissions affectées à l'évaluateur connecté.
- **FR-15** : Un `EVALUATEUR` évalue une soumission qui lui a été affectée (`Evaluation`) avec :
  - `note` (sur 10, `0.0` à `10.0`),
  - `commentaires`,
  - `avis` (`ACCEPTATION`, `REJET`, `REVISION`).
- **FR-16** : Un `EDITEUR` consulte toutes les évaluations de sa conférence ou d'une soumission de sa conférence.
- **FR-17 (Valorisation)** : L'éditeur peut enregistrer la décision finale sur une soumission (`ACCEPTEE`, `REJETEE`, `A_REVISER`).

### 3.5. Valorisation, Seeding & Qualité (Module `sifou`)
- **FR-18 (Valorisation)** : Endpoint de statistiques pour l'éditeur d'une conférence (`GET /api/conferences/{id}/stats` : nombre de soumissions, répartition par statut, avancement des évaluations, note moyenne).
- **FR-19 (Aligné TP4&5)** : Initialisation automatique d'un jeu de données de démonstration via `CommandLineRunner` (`DataSeeder` activé sur le profil `dev`, dans l'esprit de la méthode `run(String... args)` du TP4&5).

---

## 4. Règles métier (Business Rules)

| ID | Règle métier | Code HTTP en cas de violation |
| :--- | :--- | :--- |
| **BR-01** | **Rôles contextuels** : Toute autorisation (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) est vérifiée dans le contexte de la `Conference` cible. | `403 Forbidden` |
| **BR-02** | **Cumul sans doublon** : Un `UserApp` peut cumuler plusieurs rôles distincts dans la même conférence, sans doublon sur `(user_id, conference_id, role)`. | `409 Conflict` |
| **BR-03** | **Conflit d'intérêt (COI) — Règle critique** : Un évaluateur ne peut **pas** être affecté à une `Soumission` dont il est l'un des auteurs, et ne peut **pas** soumettre d'`Evaluation` pour celle-ci. | `409 Conflict` |
| **BR-04** | **Cohérence des dates** : Pour toute conférence, `dateFin >= dateDebut`. | `400 Bad Request` |
| **BR-05** | **Fenêtre de soumission** : Soumission, modification ou retrait autorisé uniquement si `Conference.etat == OUVERTE_AUX_SOUMISSIONS`. | `409 Conflict` |
| **BR-06** | **Liste des auteurs valide** : Une soumission possède au moins 1 `UserApp` auteur existant (incluant le soumissionnaire). | `400 Bad Request` |
| **BR-07** | **Validation PDF** : Fichier non vide, type MIME `application/pdf` et taille <= 10 Mo. | `400 Bad Request` |
| **BR-08** | **Affectation valide et unique** : L'utilisateur affecté doit avoir le rôle `EVALUATEUR` dans la conférence ; un même évaluateur ne peut être affecté deux fois à la même soumission. | `400 Bad Request` / `409 Conflict` |
| **BR-09** | **Affectation obligatoire pour évaluer** : Seul un évaluateur affecté peut évaluer la soumission, et une seule `Evaluation` par `AffectationEvaluation` est autorisée. | `403 Forbidden` / `409 Conflict` |
| **BR-10** | **Bornes de la note & avis** : `0.0 <= note <= 10.0` et `avis ∈ {ACCEPTATION, REJET, REVISION}`. | `400 Bad Request` |
| **BR-11** | **Confidentialité des évaluations** : Les évaluations d'une conférence ne sont consultables que par un `EDITEUR` de cette conférence (et l'évaluateur peut voir la sienne). | `403 Forbidden` |

---

## 5. Contrat de l'API REST

Préfixe global : `/api` — Toutes les réponses utilisent `ResponseEntity<...>` (conforme à `Spring boot - Controller`).

### 5.1. Utilisateurs `UserApp` & Authentification (`riadh`)

| Méthode | Endpoint | Accès | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Créer un compte `UserApp` | `201`, `400`, `409` |
| `POST` | `/api/auth/login` | Public | S'authentifier via `AuthenticationProvider` | `200`, `401` |
| `GET` | `/api/users` | Authentifié | Lister tous les `UserApp` | `200` |
| `GET` | `/api/users/{id}` | Authentifié | Récupérer un `UserApp` par ID | `200`, `404` |
| `GET` | `/api/users/by-email/{email}` | Authentifié | Récupérer un `UserApp` par email *(pattern TP Controller)* | `200`, `404` |
| `GET` | `/api/users/me` | Authentifié | Profil du `UserApp` connecté | `200` |

### 5.2. Conférences & Rôles contextuels (`moncef`)

| Méthode | Endpoint | Accès | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/conferences` | Authentifié | Créer une conférence (créateur devient `EDITEUR`) | `201`, `400` |
| `GET` | `/api/conferences` | Authentifié | Lister les conférences (`?etat=&thematique=`) | `200` |
| `GET` | `/api/conferences/{id}` | Authentifié | Détails d'une conférence | `200`, `404` |
| `PUT` | `/api/conferences/{id}` | `EDITEUR` (conf.) | Modifier une conférence | `200`, `400`, `403`, `404` |
| `PATCH` | `/api/conferences/{id}/state` | `EDITEUR` (conf.) | Changer l'état d'une conférence | `200`, `400`, `403`, `404` |
| `DELETE` | `/api/conferences/{id}` | `EDITEUR` (conf.) | Supprimer une conférence | `204`, `403`, `404`, `409` |
| `POST` | `/api/conferences/{id}/roles` | `EDITEUR` (conf.) | Attribuer un rôle à un `UserApp` sur la conférence | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/conferences/{id}/roles` | Authentifié | Lister les rôles d'une conférence | `200`, `404` |
| `DELETE` | `/api/conferences/{id}/roles/{roleId}` | `EDITEUR` (conf.) | Révoquer un rôle sur la conférence | `204`, `403`, `404` |
| `GET` | `/api/users/{userId}/roles` | Authentifié | Lister les rôles d'un `UserApp` par conférence | `200`, `404` |

### 5.3. Soumissions, `DetailsSoumission` & PDF (`moh`)

| Méthode | Endpoint | Accès | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/conferences/{confId}/soumissions` | `AUTEUR` / Authentifié | Soumettre un article (`multipart/form-data`: métadonnées + co-auteurs + PDF) | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/conferences/{confId}/soumissions` | `EDITEUR` (conf.) | Lister toutes les soumissions d'une conférence | `200`, `403`, `404` |
| `GET` | `/api/soumissions/{id}` | `EDITEUR` / Co-auteur / `EVALUATEUR` affecté | Détails d'une soumission (avec `DetailsSoumission` et auteurs) | `200`, `403`, `404` |
| `GET` | `/api/soumissions/{id}/pdf` | `EDITEUR` / Co-auteur / `EVALUATEUR` affecté | Télécharger le document PDF | `200`, `403`, `404` |
| `PUT` | `/api/soumissions/{id}` | Co-auteur (conf. ouverte) | Mettre à jour une soumission (met à jour `dateDeModification`) | `200`, `400`, `403`, `404`, `409` |
| `DELETE` | `/api/soumissions/{id}` | Co-auteur (conf. ouverte) | Retirer une soumission | `204`, `403`, `404`, `409` |
| `GET` | `/api/users/{userId}/soumissions` | Utilisateur lui-même | Lister les soumissions d'un auteur | `200`, `403`, `404` |

### 5.4. Affectations & Évaluations (`youcef`)

| Méthode | Endpoint | Accès | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/soumissions/{subId}/affectations` | `EDITEUR` (conf.) | Affecter un ou plusieurs évaluateurs (contrôle COI obligatoire) | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/soumissions/{subId}/affectations` | `EDITEUR` (conf.) | Lister les affectations d'une soumission | `200`, `403`, `404` |
| `DELETE` | `/api/affectations/{affectationId}` | `EDITEUR` (conf.) | Retirer une affectation (si non encore évaluée) | `204`, `403`, `404`, `409` |
| `GET` | `/api/evaluateurs/me/affectations` | `EVALUATEUR` | Lister les soumissions affectées à l'évaluateur connecté | `200` |
| `POST` | `/api/soumissions/{subId}/evaluations` | `EVALUATEUR` affecté | Soumettre une évaluation (`note`, `commentaires`, `avis`) — double vérif. COI | `201`, `400`, `403`, `404`, `409` |
| `PUT` | `/api/evaluations/{evalId}` | `EVALUATEUR` auteur de l'éval. | Modifier son évaluation | `200`, `400`, `403`, `404` |
| `GET` | `/api/soumissions/{subId}/evaluations` | `EDITEUR` (conf.) | Consulter les évaluations d'une soumission | `200`, `403`, `404` |
| `GET` | `/api/conferences/{confId}/evaluations` | `EDITEUR` (conf.) | Consulter toutes les évaluations d'une conférence | `200`, `403`, `404` |
| `PATCH` | `/api/soumissions/{subId}/decision` | `EDITEUR` (conf.) | Enregistrer la décision éditoriale (`ACCEPTEE`, `REJETEE`, `A_REVISER`) *(Valorisation)* | `200`, `400`, `403`, `404` |

### 5.5. Statistiques & Valorisation (`sifou`)

| Méthode | Endpoint | Accès | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/conferences/{confId}/stats` | `EDITEUR` (conf.) | Statistiques globales de la conférence (soumissions, évaluations, moyenne, taux d'acceptation) | `200`, `403`, `404` |

---

## 6. Exigences techniques & Valorisation

- **Socle minimal exigé (identique aux TPs)** :
  - `Entity` (relations JPA `@OneToOne`, `@ManyToOne`, `@OneToMany` + Lombok)
  - `Repository` (`JpaRepository` / `CrudRepository`)
  - `Service` (logique métier + contraintes)
  - `Controller` (`@RestController` + `ResponseEntity`)
  - Base **H2** (`jdbc:h2:mem:conferencedb` + console `/h2-console`) + profil optionnel PostgreSQL/MySQL
  - Tests d'intégration JUnit/MockMvc + collection **Postman**
- **Couches de valorisation (bonus note — Section 6 de l'énoncé)** :
  - `DTO` + `Mapper` (masquage de `password`, prévention des boucles JSON sur les relations bidirectionnelles)
  - `GlobalExceptionHandler` (`@RestControllerAdvice`) + exceptions métier typées
  - `Security` (`AuthenticationProvider` sur `UserApp` + JWT + `ConferenceRoleGuard`)
  - `Swagger / OpenAPI` (`/swagger-ui.html`)
  - `FileStorageService` sécurisé pour les PDF + `ConferenceStatsController` + `DataSeeder` (`CommandLineRunner`)

---

## 7. Critères d'acceptation des livrables

1. **Le rapport** : Diagramme de classes UML ou MCD + choix de conception (notamment l'évolution des modèles du TP vers les rôles contextuels), architecture en couches, endpoints + captures Postman + tests d'intégration, difficultés et solutions.
2. **Le projet Spring Boot** : Exécutable immédiatement via `mvn spring-boot:run` (base H2 `conferencedb` + `DataSeeder`), tests verts via `mvn test`.
3. **La présentation orale** : Exposé clair réparti entre les 5 membres + démo live Postman / H2 Console / Swagger.
