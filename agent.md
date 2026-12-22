# agent.md — Directives d'ingénierie alignées sur les TPs du cours

Ce fichier définit les règles techniques, conventions de nommage et invariants métier que **tous les membres de l'équipe** (et tout assistant IA utilisé durant le développement) doivent suivre afin que le projet respecte fidèlement les méthodes vues en TP (`TP4&5.pdf` et `Spring boot - Controller.pdf` — Dr Adel Khelifati) tout en intégrant proprement les couches de **valorisation** demandées dans l'énoncé.

---

## 1. Principes fondamentaux

- **Fidélité aux TPs du cours** : Respecter les patterns enseignés en TP (`UserApp`, `Soumission`, `DetailsSoumission`, annotations JPA/Lombok, `@Repository`, `@Service`, `@RestController` + `ResponseEntity`, H2 `conferencedb`, `CommandLineRunner`, `AuthenticationProvider`, tests Postman).
- **Sources de vérité** : Toujours se référer à [specs.md](./specs.md) pour les règles métier et endpoints, et à [modelisation.md](./modelisation.md) pour les entités, relations et packages.
- **Périmètre par issue** : Chaque développeur travaille uniquement dans le périmètre de son issue (`riadh`, `moncef`, `moh`, `youcef`, `sifou`).

---

## 2. Stack technique & Configuration (alignée TP)

| Composant | Choix aligné TP & Énoncé |
| :--- | :--- |
| Langage | Java 17 ou Java 21 (LTS) |
| Framework | Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Validation, Spring Security) |
| Utilitaires | **Lombok** (`@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`) — vu dans `Spring boot - Controller` |
| Base de données | **H2** (`jdbc:h2:mem:conferencedb` + H2 Console activée, identique à `TP4&5` slide 14) par défaut en dev/test ; profil optionnel **MySQL / PostgreSQL** pour persistance externe |
| Initialisation démo | **`CommandLineRunner`** (`run(String... args)`) — identique à `TP4&5` slide 6 |
| Documentation API | `springdoc-openapi` (Swagger UI — *Valorisation*) |
| Tests | JUnit 5 + Spring Boot Test (`@SpringBootTest`, `MockMvc`) + **Postman** (`http://localhost:8080/...`) |
| Build | Maven (`pom.xml`) |

---

## 3. Conventions de code calquées sur les TPs

### 3.1. Couche `entity` (Modélisation JPA)
- Nommage des entités métier en français/TP cohérent :
  - `UserApp` *(et non `User`, afin d'éviter le mot-clé SQL réservé `USER` dans H2/PostgreSQL — exactement comme dans `Spring boot - Controller`)*
  - `Conference`
  - `UserConferenceRole` *(évolution du `Role` du `TP4&5` pour gérer les rôles par conférence)*
  - `Soumission` et `DetailsSoumission` *(relation `@OneToOne(cascade = CascadeType.ALL)` reprise directement du `TP4&5`)*
  - `SoumissionAuteur`
  - `AffectationEvaluation`
  - `Evaluation`
- Annotations standard sur chaque entité :
  - `@Entity`
  - `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor` (Lombok — ne pas oublier `@NoArgsConstructor` indispensable à Hibernate/JPA ; éviter `@Data` sur les entités contenant des relations bidirectionnelles pour éviter `StackOverflowError` dans `equals`/`hashCode`/`toString`).
  - Clé primaire uniforme en `Long` sur toutes les entités :
    ```java
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    ```
    *(Cohérent avec `UserApp` dans `Spring boot - Controller` et `CrudRepository<..., Long>` dans `TP4&5` — évite tout décalage `int` vs `Long`.)*
  - Relations JPA explicites (`@OneToOne`, `@ManyToOne`, `@OneToMany`, `@JoinColumn`) avec `FetchType.LAZY` par défaut sur les associations `*ToOne`/`*ToMany` et contraintes `@Table(uniqueConstraints = ...)` / `@Column(unique = true)`.

### 3.2. Couche `repository`
- Interfaces annotées `@Repository` (comme `UserAppRepository` dans `Spring boot - Controller`).
- Étendre `JpaRepository<Entity, Long>` (sous-interface de `CrudRepository<Entity, Long>` vue en TP, qui évite le cast `(List<T>)` sur `findAll()` tout en gardant toutes les méthodes CRUD).
- Méthodes dérivées Spring Data JPA claires (`findByEmail`, `existsByEmail`, `existsBySoumissionIdAndAuteurId`, etc.).

### 3.3. Couche `service`
- Classes annotées `@Service`.
- Préférer l'injection par constructeur (`private final ...Repository ...;`) pour la testabilité (exactement comme le fait le prof dans `AppUserController`), plutôt que `@Autowired` sur champ.
- Nommage lisible et homogène inspiré de `UserAppService` : `add...` / `create...`, `find...ById`, `findAll...`, `update...`, `delete...`, et méthodes métier explicites (`assignEvaluateur`, `submitEvaluation`, `changeConferenceState`).
- Annoter les méthodes modifiant la base avec `@Transactional` et les lectures complexes avec `@Transactional(readOnly = true)`.
- Toute vérification de règle métier se fait exclusivement dans la couche `service`.

### 3.4. Couche `controller` (style `Spring boot - Controller`)
- Classes annotées `@RestController` + `@RequestMapping("/api/...")`.
- Injection du service par constructeur (`private final ...Service ...;` — exactement comme `AppUserController` slide 7).
- Retourner systématiquement `ResponseEntity<...>` :
  - Création (`@PostMapping`) : `ResponseEntity.status(HttpStatus.CREATED).body(created)` (`201 Created`)
  - Lecture / Modification (`@GetMapping`, `@PutMapping`, `@PatchMapping`) : `ResponseEntity.ok(result)` (`200 OK`)
  - Suppression (`@DeleteMapping`) : `ResponseEntity.noContent().build()` (`204 No Content`)
- Annoter les paramètres avec `@RequestBody`, `@PathVariable("...")`, `@RequestParam`, et `@Valid`.
- Aucun appel direct à un `Repository` depuis un `Controller`.

### 3.5. Couches de Valorisation (pour maximiser la note — Section 6 de l'énoncé)
Pour obtenir les points de valorisation tout en évitant les pièges classiques (exposition du champ `password` dans le JSON ou récursion infinie Jackson sur les relations bidirectionnelles) :
1. **`dto/` + `mapper/`** : Séparer les objets échangés en JSON (`*Request` / `*Response`) des entités JPA. Ne **jamais** renvoyer `UserApp.password` dans une réponse HTTP.
2. **`exception/`** : Un `@RestControllerAdvice` (`GlobalExceptionHandler`) renvoyant un objet `ErrorResponse` JSON homogène (`timestamp`, `status`, `error`, `message`, `path`).
3. **`security/`** : Authentification basée sur Spring Security + `AuthenticationProvider` / `UserDetailsService` sur `UserApp` (aligné avec le thème *"Comprendre l'Authentification Provider et le mettre en œuvre"* du cours) + `ConferenceRoleGuard` pour les rôles contextuels.
4. **OpenAPI / Swagger UI** (`springdoc-openapi`) + **Statistiques conférence** (`ConferenceStatsController`).

---

## 4. Invariants métier inviolables

1. **Rôles contextuels par conférence** : Un rôle (`EDITEUR`, `AUTEUR`, `EVALUATEUR`) est toujours lié au couple `(UserApp, Conference)`.
2. **Cumul de rôles autorisé** : Un même `UserApp` peut cumuler plusieurs rôles distincts au sein d'une même `Conference` (ex. `AUTEUR` + `EVALUATEUR`), sans doublon sur `(user_id, conference_id, role)`.
3. **Conflit d'intérêt (COI) — Règle critique** : Un utilisateur qui est l'un des auteurs d'une `Soumission` ne peut **ni être affecté** comme évaluateur sur cette soumission, **ni soumettre d'évaluation** pour celle-ci. Double vérification obligatoire (à l'affectation et à l'évaluation).
4. **Contrôle d'accès par rôle** :
   - Seul un `EDITEUR` de la conférence peut gérer la conférence, attribuer/révoquer des rôles, affecter des évaluateurs et consulter toutes les évaluations de sa conférence.
   - Seul un `AUTEUR` peut soumettre/modifier/retirer un article (uniquement lorsque la conférence est `OUVERTE_AUX_SOUMISSIONS`).
   - Seul un `EVALUATEUR` affecté à la soumission peut l'évaluer.
5. **Validité des données** :
   - `dateFin >= dateDebut` pour toute `Conference`.
   - `0 <= note <= 10` et avis dans `{ACCEPTATION, REJET, REVISION}` pour toute `Evaluation`.
   - Document d'article obligatoire au format PDF (`application/pdf`).

---

## 5. Workflow Git & Pull Requests

### Branches
- `main` : toujours compilable, tests verts.
- Branches de travail :
  - `feat/riadh-core-setup`
  - `feat/moncef-conferences-roles`
  - `feat/moh-soumissions-pdf`
  - `feat/youcef-affectations-evaluations`
  - `feat/sifou-e2e-stats-postman`

### Commits (Conventional Commits)
- `feat(conference): add contextual role assignment endpoint`
- `fix(evaluation): enforce conflict of interest rule on review creation`
- `test(soumission): add integration tests for PDF upload and DetailsSoumission`

### Checklist avant PR
- [ ] `mvn test` passe à 100 % sur H2 (`conferencedb`).
- [ ] Tous les endpoints retournent des `ResponseEntity` avec DTOs (jamais d'entité brute ni de `password`).
- [ ] Les règles métier et cas d'erreur (`400`, `403`, `404`, `409`) sont couverts par des tests d'intégration et testés sous Postman.
- [ ] La PR référence l'issue (`Closes #X`).

---

## 6. Ordre de dépendance entre les 5 modules

1. **Phase 1 (`riadh`)** : Initialise le projet Spring Boot (`pom.xml`, H2 `conferencedb`, `UserApp`, `AuthenticationProvider`/Security, `ConferenceRoleGuard`, `GlobalExceptionHandler`) et merge sur `main`.
2. **Phase 2 (`moncef`)** : Implémente `Conference` et `UserConferenceRole` (`RoleType`, `ConferenceState`).
3. **Phase 3 (Parallèle — `moh` & `youcef`)** :
   - `moh` implémente `Soumission`, `DetailsSoumission` (`@OneToOne`), `SoumissionAuteur` et `FileStorageService`.
   - `youcef` implémente `AffectationEvaluation`, `Evaluation` et la règle COI (via `SoumissionAuteurRepository.existsBySoumissionIdAndAuteurId`).
4. **Phase 4 (`sifou` + équipe)** : Implémente `ConferenceStatsService/Controller`, `DataSeeder` (`CommandLineRunner` façon TP4&5), `FullWorkflowE2EIntegrationTest`, la collection Postman et coordonne le rapport + la présentation orale.
