# Todo-list : environnement de dev NeoForge pour Minecraft 1.21.1 (Windows)

> Mis à jour pour Minecraft 1.21.1 le 22 décembre 2026. Minecraft 1.21.1 demande **Java 21 (64 bits)**.

## 1. Java (JDK 21)

- [ ] Télécharger **Eclipse Temurin 21 (JDK, Windows x64, installeur .msi)** : https://adoptium.net/temurin/releases/?version=21
- [ ] Pendant l'installation, cocher **« Set JAVA_HOME »** et **« Add to PATH »**
- [ ] Ouvrir un nouveau terminal et vérifier : `java -version` doit afficher `21.x`

*Alternative citée par la doc NeoForge : [Microsoft Build of OpenJDK 21](https://learn.microsoft.com/en-us/java/openjdk/download#openjdk-21).*

> Java 25 est déjà installé ? Garde-le, les deux versions cohabitent. Si `java -version` affiche encore `25.x`, c'est que `JAVA_HOME` ou le `PATH` pointe toujours sur Java 25 : fais-les pointer sur le dossier du JDK 21.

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
  Choisir Minecraft **1.21.1** (la page propose la version la plus récente par défaut), le plugin Gradle **ModDevGradle**, puis renseigner l'ID du mod, son nom et le package Java. Télécharger le ZIP.
- [ ] **ou MDK prêt à l'emploi** sur GitHub : https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle
  Bouton *Use this template* ou *Code → Download ZIP*.
- [ ] Décompresser dans `C:\01-Projets\9-Prive\CraftFM`, de façon que `build.gradle` soit directement dans ce dossier

> Astuce : garder le projet hors de OneDrive, comme ici. La synchro peut verrouiller des fichiers et gêner Gradle.

## 5. Personnaliser le projet

Dans `gradle.properties` :

- [ ] `mod_id` (minuscules, sans espace, ex. `monmod`)
- [ ] `mod_name`
- [ ] `mod_group_id` (ex. `com.alain.monmod`)
- [ ] `mod_license`
- [ ] Vérifier que `minecraft_version` vaut **1.21.1** et que `neo_version` commence par **21.1.** (le MDK contient `21.1.268` au 22 décembre 2026)

Dans `src/main/templates/META-INF/neoforge.mods.toml` :

- [ ] `authors` (retirer le `#` devant la ligne) et `description`
  (avec le générateur, ces deux champs peuvent être remplis dans le formulaire, rubrique *Mod Metadata*)

Dans le code :

- [ ] Renommer le package Java et la classe principale pour qu'ils collent au `mod_group_id` et au `mod_id`

## 6. Ouvrir le projet dans IntelliJ

- [ ] *File → Open* → choisir le dossier du projet (celui qui contient `build.gradle`)
- [ ] *File → Project Structure → Project → SDK* : **Temurin 21**
- [ ] *Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JVM* : **Temurin 21**
- [ ] Attendre la fin du premier import (téléchargement et décompilation de Minecraft, plusieurs minutes)

## 7. Lancer le jeu de test

- [ ] Panneau Gradle → `Tasks → mod development → runClient` (ou `gradlew runClient` dans le terminal)
- [ ] Vérifier dans le menu *Mods* que ton mod est chargé
- [ ] (Plus tard) `runServer` pour tester côté serveur, `runData` pour générer les données (modèles, recettes, langues)

## 8. Premier test

- [ ] Ajouter un objet simple (voir la doc : https://docs.neoforged.net/docs/1.21.1/items/)
- [ ] Relancer `runClient` et retrouver l'objet en jeu (onglet créatif ou `/give`)

## 9. Construire le mod

- [ ] `gradlew build`
- [ ] Récupérer le `.jar` dans `build/libs`
- [ ] Installer NeoForge 21.1.x sur un Minecraft 1.21.1 normal (installeur : https://neoforged.net/, choisir **1.21.1** dans *Minecraft Version*) et déposer le `.jar` dans le dossier `mods`

## 10. Versionner le code

- [ ] `git init`, premier commit (le `.gitignore` du MDK exclut déjà `build/` et `.gradle/`)
- [ ] (Optionnel) Créer un dépôt sur GitHub (https://github.com/new) et pousser le code

---

### Documentation utile

- Démarrer avec NeoForge 1.21.1 : https://docs.neoforged.net/docs/1.21.1/gettingstarted/
  (la doc 1.21.1 n'est plus mise à jour par NeoForge et affiche un bandeau vers la dernière version : rester sur 1.21.1, le code diffère)
- Site NeoForge (installeur, actualités) : https://neoforged.net/
- Discord NeoForge (entraide) : lien sur https://neoforged.net/
