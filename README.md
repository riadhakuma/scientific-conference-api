# Scientific Conference Management API

API REST Spring Boot de gestion de conférences scientifiques, utilisateurs et rôles contextuels, soumissions d'articles (avec PDF et co-auteurs) et évaluations.

> **Contexte académique** : Projet Spring Boot — API REST (Année universitaire 2026–2027, Dr Adel Khelifati)  
> **Équipe (5 étudiants)** : Riadh, Moncef, Moh, Youcef, Sifou  
> **État actuel** : Documentation, spécifications et modélisation prêtes — le code Spring Boot est développé par l'équipe sur des branches dédiées par module.

---

## Documentation du projet

| Document | Contenu |
| :--- | :--- |
| [specs.md](./specs.md) | Spécifications fonctionnelles, règles métier, contrat complet des endpoints REST, exigences techniques et critères de valorisation. |
| [modelisation.md](./modelisation.md) | Modélisation des données (Diagramme de classes UML, MCD/MLD), architecture en couches, arborescence cible du projet Spring Boot, diagrammes de séquence et d'états. |
| [agent.md](./agent.md) | Conventions d'ingénierie, règles d'architecture, workflow Git/PR, standards de tests et directives pour les développeurs et assistants IA. |

---

## Répartition du projet (5 modules / Issues GitHub)

| Membre | Issue | Module & Responsabilité principale |
| :--- | :--- | :--- |
| **Riadh** | `riadh` | Bootstrap Spring Boot, configuration DB/Swagger, entité `User`, authentification/garde des rôles, gestion globale des exceptions |
| **Moncef** | `moncef` | Gestion des `Conference` (cycle de vie, états, dates) et des rôles contextuels `UserConferenceRole` (cumul de rôles par conférence) |
| **Moh** | `moh` | Gestion des `Submission`, liste des co-auteurs (`SubmissionAuthor`) et stockage/téléchargement sécurisé des fichiers PDF |
| **Youcef** | `youcef` | Affectation des évaluateurs (`ReviewAssignment`), gestion des `Evaluation` (note, commentaires, avis) et règle de conflit d'intérêt (COI) |
| **Sifou** | `sifou` | Tests d'intégration E2E inter-modules, collection Postman, module Valorisation (statistiques conférence + `DataSeeder`), coordination du rapport et de la démo |

---

## Livrables attendus

- [ ] **Le rapport** : MCD/UML et choix de conception, architecture et relations entre entités, endpoints principaux et tests, difficultés rencontrées et solutions.
- [ ] **Le projet Spring Boot** : Code source complet, structuré, fonctionnel et exécutable, accompagné des tests d'intégration et de la collection Postman.
- [ ] **La présentation orale** : Présentation de la conception/architecture, explication des choix techniques et démonstration en direct de l'API.

---

## Workflow Git de l'équipe

1. **Ne jamais pousser directement sur `main`.**
2. Créer une branche depuis `main` pour chaque issue : `feat/<membre>-<module>` (ex. `feat/moncef-conferences`).
3. Respecter strictement les contrats définis dans [specs.md](./specs.md) et [modelisation.md](./modelisation.md).
4. Ouvrir une **Pull Request** liée à son issue (`Closes #<numéro>`) et faire valider par au moins un coéquipier avant le merge.
