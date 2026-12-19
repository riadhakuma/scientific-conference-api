# agent.md — Directives d'ingénierie et de collaboration

Ce fichier définit les règles techniques, les conventions de code et les invariants métier que **tous les membres de l'équipe** (et tout assistant IA utilisé pendant le développement) doivent strictement respecter.

---

## 1. Principes fondamentaux

- **Sources de vérité** : Toujours se référer à [specs.md](./specs.md) pour le comportement fonctionnel et les endpoints, et à [modelisation.md](./modelisation.md) pour les entités, relations et l'arborescence.
- **Périmètre par issue** : Chaque développeur travaille uniquement dans le périmètre de son issue (`riadh`, `moncef`, `moh`, `youcef`, `sifou`). Ne pas modifier les classes d'un autre module sans accord préalable sur la PR.
- **Zéro sur-ingénierie** : Rester fidèle à une architecture Spring Boot propre, lisible et défendable lors de la soutenance orale.

---

## 2. Stack technique imposée

| Composant | Technologie |
| :--- | :--- |
| Langage | Java 17 ou Java 21 (LTS) |
| Framework | Spring Boot 3.x (Web, Data JPA, Validation) |
| Persistance | PostgreSQL (ou MySQL) en dev/démo + H2 en mémoire pour les tests d'intégration |
| Documentation API | `springdoc-openapi` (Swagger UI) |
| Tests | JUnit 5, Spring Boot Test (`MockMvc`), AssertJ |
| Validation manuelle / Démo | Postman (collection versionnée dans `postman/`) |
| Build | Maven (`pom.xml`) |

---

## 3. Règles d'architecture (strictes)

L'application suit une architecture en couches stricte :

`Controller` -> `Service` -> `Repository` -> `Base de données`

1. **Couche `entity`** :
   - Contient uniquement la modélisation JPA (`@Entity`, `@Table`, `@Id`, relations, contraintes d'unicité).
   - Aucune logique métier lourde dans les entités.
   - Toujours préférer `FetchType.LAZY` sur les relations `@ManyToOne` / `@OneToMany` / `@ManyToMany` pour éviter les problèmes N+1.
   - Ne jamais exposer directement une entité JPA dans un contrôleur REST.
2. **Couche `repository`** :
   - Interfaces étendant `JpaRepository<Entity, Long>`.
   - Uniquement des méthodes de requêtage (derived queries ou `@Query` JPQL). Aucune logique métier.
3. **Couche `dto` et `mapper`** :
   - Séparer explicitement les DTO de requête (`*Request`) et de réponse (`*Response`).
   - Appliquer les annotations Jakarta Validation (`@NotBlank`, `@NotNull`, `@Email`, `@Min`, `@Max`, `@Size`) sur tous les DTO entrants.
   - Utiliser des mappers dédiés (classes `@Component` manuelles ou MapStruct) pour convertir `Entity <-> DTO`.
4. **Couche `service`** :
   - Toute la logique métier et toutes les vérifications de règles métier vivent ici.
   - Utiliser l'injection par constructeur (jamais `@Autowired` sur les champs).
   - Annoter les méthodes d'écriture avec `@Transactional` et les lectures complexes avec `@Transactional(readOnly = true)`.
   - Lever uniquement des exceptions métier typées (`ResourceNotFoundException`, `BusinessRuleException`, `ConflictOfInterestException`, `UnauthorizedActionException`, `DuplicateResourceException`).
5. **Couche `controller`** :
   - Contrôleurs légers (`@RestController`, `@RequestMapping("/api/...")`) qui valident les entrées (`@Valid`), délèguent au `Service` et retournent des `ResponseEntity<*>` avec les bons codes HTTP (`200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`).
   - Aucun accès direct à un `Repository` depuis un `Controller`.
6. **Couche `exception`** :
   - Un `@RestControllerAdvice` central (`GlobalExceptionHandler`) traduit toutes les exceptions en une réponse JSON uniforme :
     ```json
     {
       "timestamp": "2026-12-20T10:15:30Z",
       "status": 409,
       "error": "Conflict",
       "message": "Un évaluateur ne peut pas évaluer une soumission dont il est l'un des auteurs.",
       "path": "/api/submissions/12/assignments"
     }
     ```

---

## 4. Invariants métier inviolables

Toute implémentation doit garantir ces règles à 100 % :

1. **Rôles contextuels par conférence** : Un rôle (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) n'est jamais global ; il est toujours lié au couple `(user, conference)`.
2. **Cumul de rôles autorisé** : Un même utilisateur peut détenir plusieurs rôles distincts au sein d'une même conférence (ex. `AUTEUR` et `EVALUATEUR`), mais sans doublon sur le triplet `(user_id, conference_id, role)`.
3. **Interdiction de conflit d'intérêt (COI)** : Un utilisateur qui figure parmi les auteurs d'une soumission ne peut **ni être affecté** comme évaluateur sur cette soumission, **ni soumettre d'évaluation** pour celle-ci. Cette vérification doit être faite à l'affectation **et** à la soumission de l'évaluation.
4. **Autorisations par rôle** :
   - Seul un `EDITEUR` de la conférence peut modifier la conférence, gérer les rôles de la conférence, affecter des soumissions aux évaluateurs et consulter toutes les évaluations de la conférence.
   - Seul un `AUTEUR` peut soumettre un article (uniquement lorsque la conférence est à l'état `OUVERTE_AUX_SOUMISSIONS`).
   - Seul un `EVALUATEUR` explicitement affecté à une soumission peut l'évaluer.
5. **Intégrité des données** :
   - `dateFin >= dateDebut` pour toute conférence.
   - `0 <= note <= 10` pour toute évaluation.
   - Fichier d'article obligatoire au format PDF (`application/pdf`).

---

## 5. Conventions de nommage & Style

- **Langue du code** : Anglais cohérent pour les noms de classes, méthodes, packages, variables et endpoints REST (ex. `Conference`, `Submission`, `ReviewAssignment`, `Evaluation`, `/api/conferences`). Les libellés d'erreurs et la documentation peuvent être en français.
- **Endpoints REST** : Noms de ressources au pluriel, en minuscules, séparés par des tirets (`kebab-case`), sans verbes dans les URLs sauf action métier explicite.
- **Formatage** : Indentation 4 espaces, pas d'imports wildcard (`*`), méthodes courtes et focalisées.

---

## 6. Workflow Git & Pull Requests

### Nommage des branches
- `main` : branche protégée, toujours compilable et avec tests verts.
- Branches de travail :
  - `feat/riadh-core-setup`
  - `feat/moncef-conferences-roles`
  - `feat/moh-submissions-pdf`
  - `feat/youcef-assignments-evaluations`
  - `feat/sifou-e2e-stats-postman`

### Convention de commits (Conventional Commits)
- `feat(conference): add contextual role assignment endpoint`
- `fix(evaluation): enforce conflict of interest check on review creation`
- `test(submission): add integration tests for PDF upload validation`
- `docs(readme): update local startup instructions`

### Checklist avant ouverture de PR
- [ ] `mvn test` passe à 100 % en local (profil `test` avec H2).
- [ ] Les nouveaux endpoints sont documentés (annotations OpenAPI ou table mise à jour) et testés dans Postman.
- [ ] Les règles métier et cas d'erreur (400, 403, 404, 409) sont couverts par des tests d'intégration.
- [ ] Aucun fichier temporaire, secret, ou PDF de test local n'est commité.
- [ ] La PR référence l'issue assignée (`Closes #X`).

---

## 7. Ordre de dépendance entre les 5 modules

1. **Phase 1 (Fondation — `riadh`)** : Initialise le projet Spring Boot (`pom.xml`, config DB, `User`, exceptions globales, garde des rôles) et merge sur `main`.
2. **Phase 2 (Noyau conférences — `moncef`)** : Implémente `Conference` et `UserConferenceRole` dès que Phase 1 est mergée (ou en parallèle avec les interfaces définies dans `modelisation.md`).
3. **Phase 3 (Parallèle — `moh` & `youcef`)** :
   - `moh` implémente `Submission`, `SubmissionAuthor` et `FileStorageService`.
   - `youcef` implémente `ReviewAssignment`, `Evaluation` et le contrôle COI (en s'appuyant sur la méthode `isUserAuthorOfSubmission` exposée par le module `Submission`).
4. **Phase 4 (Intégration, Valorisation & Livrables — `sifou` + toute l'équipe)** :
   - `sifou` implémente le module Statistiques + `DataSeeder`, écrit les tests d'intégration E2E complets, finalise la collection Postman et coordonne le rapport + la démo orale.
