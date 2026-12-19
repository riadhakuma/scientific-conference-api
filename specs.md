# specs.md — Spécifications fonctionnelles et techniques

**Projet** : Développement d'une API REST de gestion de conférences scientifiques  
**Framework** : Spring Boot / Spring Data JPA  
**Année universitaire** : 2026–2027 (Dr Adel Khelifati)

---

## 1. Objectif du projet

Concevoir et développer, avec Spring Boot, une API REST permettant de gérer des conférences scientifiques, leurs utilisateurs et rôles contextuels, les soumissions d'articles (avec document PDF et co-auteurs) ainsi que les évaluations par les pairs. L'API doit assurer la persistance relationnelle des données, faire respecter strictement les règles métier et être validée par des tests d'intégration et une collection Postman.

---

## 2. Acteurs et rôles contextuels

Les rôles sont **toujours attachés à une conférence donnée** (et non globaux à la plateforme).

| Rôle (`RoleType`) | Responsabilités dans le contexte d'une conférence |
| :--- | :--- |
| **`EDITEUR`** | Crée et gère la conférence (informations, dates, changement d'état), gère les rôles des utilisateurs sur la conférence, affecte les soumissions aux évaluateurs, consulte l'ensemble des évaluations de la conférence et ses statistiques. |
| **`AUTEUR`** | Soumet un ou plusieurs articles (avec PDF et liste des co-auteurs) à une conférence ouverte aux soumissions, consulte et met à jour ses soumissions tant que la conférence est ouverte. |
| **`EVALUATEUR`** | Consulte les soumissions qui lui sont affectées dans une conférence et soumet une évaluation (note, commentaires, avis). |

> **Cumul de rôles** : Un même utilisateur peut cumuler plusieurs rôles au sein d'une même conférence (ex. `AUTEUR` et `EVALUATEUR` dans la conférence C1, et `EDITEUR` dans la conférence C2).

---

## 3. Exigences fonctionnelles

### 3.1. Gestion des utilisateurs (Module `riadh`)
- **FR-01** : Inscription / création d'un utilisateur (`nom`, `prenom`, `email` unique, `motDePasse`, `affiliation`).
- **FR-02** : Authentification / identification de l'utilisateur courant (JWT via Spring Security ou mécanisme d'authentification propre permettant d'identifier l'appelant sur chaque requête protégée).
- **FR-03** : Consultation du profil d'un utilisateur et liste des utilisateurs (utile pour sélectionner des co-auteurs ou des évaluateurs).

### 3.2. Gestion des conférences et des rôles (Module `moncef`)
- **FR-04** : Créer une conférence scientifique comportant : `titre`, `thematique`, `dateDebut`, `dateFin`, `etat`. Le créateur reçoit automatiquement le rôle `EDITEUR` sur cette conférence.
- **FR-05** : Consulter une conférence par son ID, lister les conférences avec filtrage optionnel (`etat`, `thematique`).
- **FR-06** : Modifier les informations d'une conférence et faire évoluer son état (`OUVERTE_AUX_SOUMISSIONS`, `EN_EVALUATION`, `FERMEE`, `TERMINEE`).
- **FR-07** : Supprimer ou archiver une conférence (uniquement par son `EDITEUR`, selon contraintes d'intégrité).
- **FR-08** : Attribuer un ou plusieurs rôles (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) à un utilisateur dans le contexte d'une conférence, lister les rôles d'une conférence ou d'un utilisateur, et révoquer un rôle.

### 3.3. Gestion des soumissions et PDF (Module `moh`)
- **FR-09** : Soumettre un article à une conférence comprenant : `titre`, `resume`, le **document PDF** de l'article et la **liste de ses auteurs** (1 ou plusieurs utilisateurs).
- **FR-10** : Télécharger le document PDF associé à une soumission (`GET /api/submissions/{id}/pdf`).
- **FR-11** : Consulter les détails d'une soumission, lister les soumissions d'une conférence (éditeur) et lister les soumissions d'un auteur.
- **FR-12** : Mettre à jour une soumission (métadonnées, co-auteurs ou remplacement du PDF) ou la retirer tant que la conférence est à l'état `OUVERTE_AUX_SOUMISSIONS`.

### 3.4. Affectation des évaluateurs et gestion des évaluations (Module `youcef`)
- **FR-13** : Un `EDITEUR` de la conférence affecte une soumission à un ou plusieurs utilisateurs disposant du rôle `EVALUATEUR` dans cette conférence.
- **FR-14** : Consulter les affectations d'une soumission (éditeur) et les soumissions affectées à un évaluateur donné.
- **FR-15** : Un `EVALUATEUR` évalue une soumission qui lui a été affectée en fournissant :
  - une **note** (ex. sur 10, `0.0` à `10.0`),
  - des **commentaires** détaillés,
  - un **avis** (`ACCEPTATION`, `REJET`, `REVISION`).
- **FR-16** : Un `EDITEUR` consulte toutes les évaluations d'une conférence ou d'une soumission spécifique de sa conférence.
- **FR-17 (Valorisation)** : L'éditeur peut enregistrer la décision finale sur une soumission (`ACCEPTEE`, `REJETEE`, `A_REVISER`) après consultation des évaluations.

### 3.5. Valorisation, Qualité & Observabilité (Module `sifou`)
- **FR-18 (Valorisation)** : Endpoint de statistiques pour l'éditeur d'une conférence (`GET /api/conferences/{id}/stats` : nombre total de soumissions, répartition par statut, nombre d'évaluations complétées vs en attente, moyenne des notes).
- **FR-19 (Valorisation)** : Jeu de données de démonstration (`DataSeeder` activé uniquement sur le profil `dev`) pour faciliter le lancement et la soutenance orale.

---

## 4. Règles métier (Business Rules)

| ID | Règle métier | Code HTTP en cas de violation |
| :--- | :--- | :--- |
| **BR-01** | **Rôles contextuels** : Tout contrôle de droit (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) est vérifié dans le contexte de la conférence cible. | `403 Forbidden` |
| **BR-02** | **Cumul sans doublon** : Un utilisateur peut avoir plusieurs rôles différents dans une conférence, mais ne peut pas recevoir deux fois le même rôle pour la même conférence. | `409 Conflict` |
| **BR-03** | **Conflit d'intérêt (COI) — Règle critique** : Un évaluateur ne peut **pas** être affecté à une soumission dont il est l'un des auteurs, et ne peut **pas** soumettre d'évaluation pour cette soumission. | `409 Conflict` ou `403 Forbidden` |
| **BR-04** | **Cohérence des dates** : Pour toute conférence, `dateFin` doit être postérieure ou égale à `dateDebut`. | `400 Bad Request` |
| **BR-05** | **Fenêtre de soumission** : Un article ne peut être soumis, modifié ou retiré que si la conférence est à l'état `OUVERTE_AUX_SOUMISSIONS`. | `409 Conflict` |
| **BR-06** | **Liste des auteurs valide** : Une soumission doit comporter au moins un auteur valide existant en base (incluant l'auteur soumissionnaire). | `400 Bad Request` |
| **BR-07** | **Validation du PDF** : Le document joint doit être non vide, de type MIME `application/pdf` et respecter la taille maximale configurée (ex. 10 Mo). | `400 Bad Request` |
| **BR-08** | **Unicité de l'affectation** : Un même évaluateur ne peut pas être affecté deux fois à la même soumission. De plus, il doit posséder le rôle `EVALUATEUR` dans la conférence concernée. | `409 Conflict` / `400 Bad Request` |
| **BR-09** | **Affectation obligatoire pour évaluer** : Seul un évaluateur explicitement affecté à la soumission peut créer ou modifier son évaluation, et une seule évaluation par couple `(soumission, évaluateur)` est autorisée. | `403 Forbidden` / `409 Conflict` |
| **BR-10** | **Bornes de la note** : La note attribuée doit être comprise entre `0` et `10` inclus, et l'avis doit appartenir à `{ACCEPTATION, REJET, REVISION}`. | `400 Bad Request` |
| **BR-11** | **Confidentialité des évaluations** : Les évaluations d'une conférence ne sont consultables que par un `EDITEUR` de cette conférence (et chaque évaluateur peut voir sa propre évaluation). | `403 Forbidden` |

---

## 5. Contrat de l'API REST

Préfixe global : `/api`

### 5.1. Utilisateurs & Authentification (`riadh`)

| Méthode | Endpoint | Rôle requis | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Créer un compte utilisateur | `201`, `400`, `409` |
| `POST` | `/api/auth/login` | Public | S'authentifier et obtenir un token (JWT) | `200`, `401` |
| `GET` | `/api/users` | Authentifié | Lister les utilisateurs | `200` |
| `GET` | `/api/users/{id}` | Authentifié | Récupérer un utilisateur par ID | `200`, `404` |
| `GET` | `/api/users/me` | Authentifié | Profil de l'utilisateur connecté | `200` |

### 5.2. Conférences & Rôles contextuels (`moncef`)

| Méthode | Endpoint | Rôle requis | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/conferences` | Authentifié | Créer une conférence (devient `EDITEUR`) | `201`, `400` |
| `GET` | `/api/conferences` | Authentifié | Lister les conférences (filtres `?etat=&thematique=`) | `200` |
| `GET` | `/api/conferences/{id}` | Authentifié | Détails d'une conférence | `200`, `404` |
| `PUT` | `/api/conferences/{id}` | `EDITEUR` (conf.) | Modifier les informations d'une conférence | `200`, `400`, `403`, `404` |
| `PATCH` | `/api/conferences/{id}/state` | `EDITEUR` (conf.) | Changer l'état d'une conférence | `200`, `400`, `403`, `404` |
| `DELETE` | `/api/conferences/{id}` | `EDITEUR` (conf.) | Supprimer une conférence | `204`, `403`, `404`, `409` |
| `POST` | `/api/conferences/{id}/roles` | `EDITEUR` (conf.) | Attribuer un rôle à un utilisateur sur la conférence | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/conferences/{id}/roles` | Authentifié | Lister les rôles attribués dans la conférence | `200`, `404` |
| `DELETE` | `/api/conferences/{id}/roles/{roleId}` | `EDITEUR` (conf.) | Révoquer un rôle sur la conférence | `204`, `403`, `404` |
| `GET` | `/api/users/{userId}/roles` | Authentifié | Lister les rôles d'un utilisateur par conférence | `200`, `404` |

### 5.3. Soumissions & Documents PDF (`moh`)

| Méthode | Endpoint | Rôle requis | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/conferences/{confId}/submissions` | `AUTEUR` / Authentifié | Soumettre un article (`multipart/form-data`: métadonnées + co-auteurs + fichier PDF) | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/conferences/{confId}/submissions` | `EDITEUR` (conf.) | Lister toutes les soumissions d'une conférence | `200`, `403`, `404` |
| `GET` | `/api/submissions/{id}` | `EDITEUR` / Co-auteur / `EVALUATEUR` affecté | Consulter les détails d'une soumission | `200`, `403`, `404` |
| `GET` | `/api/submissions/{id}/pdf` | `EDITEUR` / Co-auteur / `EVALUATEUR` affecté | Télécharger le document PDF de l'article | `200`, `403`, `404` |
| `PUT` | `/api/submissions/{id}` | Co-auteur (conf. ouverte) | Mettre à jour une soumission (métadonnées / auteurs / PDF) | `200`, `400`, `403`, `404`, `409` |
| `DELETE` | `/api/submissions/{id}` | Co-auteur (conf. ouverte) | Retirer une soumission | `204`, `403`, `404`, `409` |
| `GET` | `/api/users/{userId}/submissions` | Utilisateur lui-même | Lister les soumissions dont l'utilisateur est auteur | `200`, `403`, `404` |

### 5.4. Affectations & Évaluations (`youcef`)

| Méthode | Endpoint | Rôle requis | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/submissions/{subId}/assignments` | `EDITEUR` (conf.) | Affecter une soumission à un ou plusieurs évaluateurs (vérification COI) | `201`, `400`, `403`, `404`, `409` |
| `GET` | `/api/submissions/{subId}/assignments` | `EDITEUR` (conf.) | Lister les évaluateurs affectés à une soumission | `200`, `403`, `404` |
| `DELETE` | `/api/assignments/{assignmentId}` | `EDITEUR` (conf.) | Retirer une affectation (si aucune évaluation soumise) | `204`, `403`, `404`, `409` |
| `GET` | `/api/evaluators/me/assignments` | `EVALUATEUR` | Lister les soumissions affectées à l'évaluateur connecté | `200` |
| `POST` | `/api/submissions/{subId}/evaluations` | `EVALUATEUR` affecté | Soumettre une évaluation (`note`, `commentaires`, `avis`) — vérifie COI | `201`, `400`, `403`, `404`, `409` |
| `PUT` | `/api/evaluations/{evalId}` | `EVALUATEUR` auteur de l'éval. | Modifier son évaluation | `200`, `400`, `403`, `404` |
| `GET` | `/api/submissions/{subId}/evaluations` | `EDITEUR` (conf.) | Consulter les évaluations d'une soumission | `200`, `403`, `404` |
| `GET` | `/api/conferences/{confId}/evaluations` | `EDITEUR` (conf.) | Consulter toutes les évaluations d'une conférence | `200`, `403`, `404` |
| `PATCH` | `/api/submissions/{subId}/decision` | `EDITEUR` (conf.) | Enregistrer la décision éditoriale (`ACCEPTEE`, `REJETEE`, `A_REVISER`) *(Valorisation)* | `200`, `400`, `403`, `404` |

### 5.5. Statistiques & Valorisation (`sifou`)

| Méthode | Endpoint | Rôle requis | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/conferences/{confId}/stats` | `EDITEUR` (conf.) | Statistiques globales de la conférence (soumissions, évaluations, moyenne, taux d'acceptation) | `200`, `403`, `404` |

---

## 6. Exigences techniques et de qualité

- **Architecture minimale obligatoire** : `Entity`, `Repository`, `Service`, `Controller`.
- **Couches de valorisation retenues** :
  - `DTO` + `Mapper` (isolation du contrat API).
  - `Exception` (`@RestControllerAdvice` + exceptions métier).
  - `Security` (Spring Security + JWT ou garde de rôles contextuels).
  - `Swagger / OpenAPI` (documentation interactive accessible sur `/swagger-ui.html`).
  - `Storage` (service dédié à la gestion sécurisée des fichiers PDF).
- **Tests d'intégration obligatoires** :
  - Chaque module fournit des tests d'intégration Spring Boot (`@SpringBootTest` + `MockMvc` sur H2).
  - Une suite E2E complète vérifie le scénario complet et **toutes les règles métier** (en particulier le cumul des rôles contextuels et l'interdiction de conflit d'intérêt).
- **Collection Postman** : Exportée dans `postman/` avec variables d'environnement et scénarios positifs/négatifs.

---

## 7. Critères d'acceptation des livrables

1. **Le rapport** :
   - Diagramme de classes UML ou MCD (MERISE) complet + justification des choix de conception.
   - Description de l'architecture, des relations JPA et des couches de valorisation.
   - Catalogue des endpoints principaux, exemples de requêtes/réponses et résultats des tests (JUnit + Postman).
   - Difficultés rencontrées (ex. rôles contextuels, COI, upload multipart PDF) et solutions retenues.
2. **Le projet Spring Boot** :
   - Compilation et lancement sans erreur (`mvn spring-boot:run`), tests verts (`mvn test`), guide de démarrage clair dans `README.md`.
3. **La présentation orale** :
   - Exposé structuré de la conception et de l'architecture, répartition claire entre les 5 membres, démonstration live fluide via Postman / Swagger.
