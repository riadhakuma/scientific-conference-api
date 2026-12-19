# Scientific Conference Management API

API REST Spring Boot de gestion de conférences scientifiques, utilisateurs (`UserApp`) et rôles contextuels, soumissions d'articles (`Soumission` avec PDF et co-auteurs) et évaluations (`Evaluation`).

> **Contexte académique** : Projet Spring Boot — API REST (Année universitaire 2026–2027, Dr Adel Khelifati)  
> **Alignement cours & TP** : Structure, nommage des entités (`UserApp`, `Soumission`, `DetailsSoumission`, `Conference`, `Evaluation`), relations JPA, `ResponseEntity`, H2 (`jdbc:h2:mem:conferencedb`), `CommandLineRunner` et Spring Security (`AuthenticationProvider`) calqués sur les supports de TP du module (`TP4&5` et `Spring boot - Controller`).  
> **Équipe (5 étudiants)** : Riadh, Moncef, Moh, Youcef, Sifou  
> **État actuel** : Documentation, spécifications et modélisation prêtes — le code Spring Boot est développé par l'équipe sur des branches dédiées par module.

---

## Documentation du projet

| Document | Contenu |
| :--- | :--- |
| [specs.md](./specs.md) | Spécifications fonctionnelles, règles métier, contrat complet des endpoints REST, exigences techniques et couches de valorisation. |
| [modelisation.md](./modelisation.md) | Modélisation UML / MLD alignée sur les TPs, architecture en couches (Socle TP + Valorisation), arborescence cible Spring Boot, diagrammes d'états et de séquence. |
| [agent.md](./agent.md) | Conventions exactes issues des TPs (annotations JPA, Lombok, `CrudRepository`/`JpaRepository`, `ResponseEntity`, `CommandLineRunner`, `H2`), règles d'architecture et workflow Git/PR. |

---

## Répartition du projet (5 modules / Issues GitHub)

| Membre | Issue | Module & Responsabilité principale |
| :--- | :--- | :--- |
| **Riadh** | `#1` (`riadh`) | Bootstrap Spring Boot + H2 (`conferencedb`), entité `UserApp`, Spring Security (`AuthenticationProvider`) + `ConferenceRoleGuard`, `GlobalExceptionHandler`, Swagger |
| **Moncef** | `#2` (`moncef`) | Entités `Conference` et `UserConferenceRole` (évolution contextuelle du `Role` du TP4&5), gestion des états et cumul des rôles par conférence |
| **Moh** | `#3` (`moh`) | Entités `Soumission`, `DetailsSoumission` (`@OneToOne` du TP4&5), `SoumissionAuteur` (co-auteurs) et `FileStorageService` (upload/téléchargement PDF) |
| **Youcef** | `#4` (`youcef`) | Entités `AffectationEvaluation` et `Evaluation`, affectation par l'éditeur, saisie/consultation des évaluations et règle de conflit d'intérêt (COI) |
| **Sifou** | `#5` (`sifou`) | Tests d'intégration E2E, collection Postman, `CommandLineRunner` (`DataSeeder` façon TP4&5), module Statistiques (valorisation), rapport & démo orale |

---

## Livrables attendus

- [ ] **Le rapport** : MCD/UML et choix de conception, architecture et relations JPA, endpoints principaux et tests Postman/JUnit, difficultés rencontrées et solutions.
- [ ] **Le projet Spring Boot** : Code source complet, structuré, fonctionnel et exécutable (`jdbc:h2:mem:conferencedb` + profil MySQL/PostgreSQL optionnel).
- [ ] **La présentation orale** : Présentation de la conception/architecture, explication des choix techniques et démonstration live de l'API sous Postman.

---

## Workflow Git de l'équipe

1. **Ne jamais pousser directement sur `main`.**
2. Créer une branche depuis `main` pour chaque issue : `feat/<membre>-<module>`.
3. Suivre exactement les conventions de [agent.md](./agent.md), [specs.md](./specs.md) et [modelisation.md](./modelisation.md).
4. Ouvrir une **Pull Request** liée à son issue (`Closes #<numéro>`) et faire relire par un coéquipier avant de merger.
