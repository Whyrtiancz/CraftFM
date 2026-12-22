# Todo-list : environnement de dev NeoForge pour Minecraft 26.4 (Windows)

> Liens vérifiés le 21 décembre 2026 (pages officielles). Les versions de Minecraft 26.x demandent **Java 25 (64 bits)**.

## 1. Java (JDK 25)

- [ ] Télécharger **Eclipse Temurin 25 (JDK, Windows x64, installeur .msi)** : https://adoptium.net/temurin/releases/?version=25
- [ ] Pendant l'installation, cocher **« Set JAVA_HOME »** et **« Add to PATH »**
- [ ] Ouvrir un nouveau terminal et vérifier : `java -version` doit afficher `25.x`

*Alternative citée par la doc NeoForge : [Microsoft Build of OpenJDK 25](https://learn.microsoft.com/en-us/java/openjdk/download#openjdk-25).*

## 2. IDE

- [ ] Télécharger et installer **IntelliJ IDEA** : https://www.jetbrains.com/idea/download/?section=windows
  (la version gratuite suffit ; depuis 2025.3, Community et Ultimate sont réunies dans un seul installeur, les fonctions gratuites restent sans abonnement)
- [ ] Installer le plugin **Minecraft Development** : dans IntelliJ, *Settings → Plugins → Marketplace*, chercher « Minecraft Development »
  Page du plugin : https://plugins.jetbrains.com/plugin/8327 · Code source : https://github.com/minecraft-dev/MinecraftDev
- [ ] Redémarrer IntelliJ

## 3. Git

- [ ] Télécharger et installer **Git pour Windows** : https://git-scm.com/install/windows
- [ ] Configurer son identité :
  ```
  git config --global user.name "Ton Nom"
  git config --global user.email "ton@email"
  ```
- [ ] Vérifier : `git --version`

## 4. Générer le projet du mod

Au choix :

- [ ] **Générateur officiel** (recommandé) : https://neoforged.net/mod-generator/
  Choisir Minecraft **26.4**, le plugin Gradle **ModDevGradle**, puis renseigner l'ID du mod, son nom et le package Java. Télécharger le ZIP.
- [ ] **ou MDK prêt à l'emploi** sur GitHub :
  - 26.4 : https://github.com/NeoForgeMDKs/MDK-26.4-ModDevGradle
  - 26.4.1 (correctif) : https://github.com/NeoForgeMDKs/MDK-26.4.1-ModDevGradle
  Bouton *Use this template* ou *Code → Download ZIP*.
- [ ] Décompresser dans `C:\Users\AlainGUEFFIER\OneDrive\03-Projets\Minecraft\<nom-du-mod>`

> Astuce : OneDrive peut gêner Gradle (fichiers verrouillés pendant la synchro). En cas d'erreurs bizarres, exclure le dossier `build` et `.gradle` de la synchro ou mettre le projet hors OneDrive.

## 5. Personnaliser `gradle.properties`

- [ ] `mod_id` (minuscules, sans espace, ex. `monmod`)
- [ ] `mod_name`
- [ ] `mod_group_id` (ex. `com.alain.monmod`)
- [ ] `mod_authors`, `mod_license`, `mod_description`
- [ ] Vérifier que `minecraft_version` pointe sur **26.4** et que `neo_version` correspond
- [ ] Renommer le package Java et la classe principale pour qu'ils collent au `mod_group_id` et au `mod_id`

## 6. Ouvrir le projet dans IntelliJ

- [ ] *File → Open* → choisir le dossier du projet (celui qui contient `build.gradle`)
- [ ] *File → Project Structure → Project → SDK* : **Temurin 25**
- [ ] *Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JVM* : **Temurin 25**
- [ ] Attendre la fin du premier import (téléchargement et décompilation de Minecraft, plusieurs minutes)

## 7. Lancer le jeu de test

- [ ] Panneau Gradle → `Tasks → mod development → runClient` (ou `gradlew runClient` dans le terminal)
- [ ] Vérifier dans le menu *Mods* que ton mod est chargé
- [ ] (Plus tard) `runServer` pour tester côté serveur, `runData` pour générer les données (modèles, recettes, langues)

## 8. Premier test

- [ ] Ajouter un objet simple (voir la doc : https://docs.neoforged.net/docs/items/)
- [ ] Relancer `runClient` et retrouver l'objet en jeu (onglet créatif ou `/give`)

## 9. Construire le mod

- [ ] `gradlew build`
- [ ] Récupérer le `.jar` dans `build/libs`
- [ ] Installer NeoForge 26.4 sur un Minecraft normal (installeur : https://neoforged.net/) et déposer le `.jar` dans le dossier `mods`

## 10. Versionner le code

- [ ] `git init`, premier commit (le `.gitignore` du MDK exclut déjà `build/` et `.gradle/`)
- [ ] (Optionnel) Créer un dépôt sur GitHub (https://github.com/new) et pousser le code

---

### Documentation utile

- Démarrer avec NeoForge : https://docs.neoforged.net/docs/gettingstarted/
- Site NeoForge (installeur, actualités) : https://neoforged.net/
- Discord NeoForge (entraide) : lien sur https://neoforged.net/
