# Guide : VM Linux de test pour le mod NeoForge (Minecraft 26.4)

> Infos vérifiées le 21 décembre 2026 sur les pages officielles (liens en bas de chaque étape).
> Objectif : une VM Ubuntu sur ton PC fixe Windows, dans laquelle Claude peut compiler le mod, lancer `runClient` et lire les logs à distance.

## Ce qu'il faut savoir avant de commencer

- **Compiler, `runServer` et les GameTests** marchent déjà dans le cloud, sans VM. La VM sert à tester le **client graphique**.
- **Le contrôle de l'ordinateur (cliquer en jeu) n'existe pas sous Linux.** L'app Claude de bureau est disponible sous Linux en bêta depuis juin 2026, mais la doc officielle indique que *Computer Use* n'y est pas encore disponible. Dans la VM, Claude testera donc via les logs, les captures d'écran du jeu et les GameTests. Si tu veux un jour que Claude clique en jeu, ce sera sur Windows directement (app de bureau Windows), pas dans la VM.
- **Remote Control fonctionne sous Linux** : c'est ce qui permet à Claude de piloter Claude Code dans la VM depuis le projet.
- Il faut un abonnement **Pro, Max, Ultra, Team ou Enterprise** (le plan gratuit n'inclut pas Claude Code).

---

## 1. Choisir et installer l'hyperviseur (sous Windows)

**Recommandé : VMware Workstation Pro**, gratuit pour un usage personnel depuis novembre 2024. C'est celui qui gère le mieux la 3D (OpenGL) des invités Linux, ce dont Minecraft a besoin.

- [ ] Télécharger VMware Workstation Pro (version 26H1 ou plus récente) depuis le portail Broadcom : https://support.broadcom.com/group/ecx/productdownloads?subfamily=VMware%20Workstation%20Pro (compte Broadcom gratuit requis)
- [ ] Installer avec les options par défaut, choisir la licence « Personal Use »

**Alternative : VirtualBox 7.2 ou plus**, open source. La 7.2 a corrigé une partie des soucis 3D des invités Linux, mais l'accélération reste moins fiable que VMware.

- [ ] Téléchargement : https://www.virtualbox.org/wiki/Downloads

**À éviter pour ce besoin : Hyper-V**, dont la 3D pour invités Linux est très limitée.

> Si Hyper-V, WSL 2 ou la « sécurité basée sur la virtualisation » sont actifs sur ton PC, VMware et VirtualBox tournent quand même mais un peu plus lentement. Rien à faire si les performances te conviennent.

## 2. Télécharger Ubuntu

- [ ] Télécharger **Ubuntu Desktop 24.04 LTS** (ISO 64 bits) : https://ubuntu.com/download/desktop
  *(La 26.04 LTS existe aussi ; la 24.04 reste la plus éprouvée avec les outils de virtualisation.)*

## 3. Créer la VM

Réglages conseillés :

| Réglage | Valeur |
|---|---|
| Processeurs | 4 cœurs |
| Mémoire | 8 Go (Minecraft + Gradle) |
| Disque | 40 Go minimum, 60 Go si tu peux |
| Affichage | **Accélération 3D activée**, mémoire graphique au maximum proposé |
| Réseau | NAT (par défaut) |

- [ ] **VMware** : *File → New Virtual Machine → Typical*, choisir l'ISO, puis *Customize Hardware* : CPU, RAM, et dans *Display* cocher **Accelerate 3D graphics** et mettre la mémoire graphique au maximum
- [ ] **VirtualBox** : *Nouvelle*, choisir l'ISO, puis *Configuration → Affichage* : contrôleur **VMSVGA**, cocher **Activer l'accélération 3D**, mémoire vidéo au maximum (128 Mo ou plus)
- [ ] Démarrer la VM et installer Ubuntu (installation normale, cocher « Installer les logiciels tiers »)
- [ ] Choisir un nom de machine reconnaissable, par exemple `vm-minecraft-test` (il apparaîtra dans les noms de sessions Remote Control)

## 4. Mettre Ubuntu à jour et installer les intégrations

Dans un terminal de la VM (`Ctrl+Alt+T`) :

- [ ] Mettre à jour :
  ```bash
  sudo apt update && sudo apt full-upgrade -y
  ```
- [ ] Outils d'intégration :
  - **VMware** : `sudo apt install -y open-vm-tools-desktop`
  - **VirtualBox** : menu *Périphériques → Insérer l'image CD des Additions invité*, puis lancer `autorun.sh`
- [ ] Redémarrer la VM
- [ ] Vérifier que la 3D est active :
  ```bash
  sudo apt install -y mesa-utils
  glxinfo -B
  ```
  La ligne `OpenGL core profile version` doit afficher **3.3 ou plus** et le renderer ne doit pas être `llvmpipe` (rendu logiciel, trop lent).

## 5. Installer Java 25, Git et les outils

Minecraft 26.x demande **Java 25 (64 bits)**. On utilise Eclipse Temurin, la même distribution que sur Windows.

- [ ] Ajouter le dépôt Adoptium et installer le JDK 25 :
  ```bash
  sudo apt install -y wget apt-transport-https gpg
  wget -qO - https://packages.adoptium.net/artifactory/api/gpg/key/public | gpg --dearmor | sudo tee /etc/apt/trusted.gpg.d/adoptium.gpg > /dev/null
  echo "deb https://packages.adoptium.net/artifactory/deb $(awk -F= '/^VERSION_CODENAME/{print$2}' /etc/os-release) main" | sudo tee /etc/apt/sources.list.d/adoptium.list
  sudo apt update && sudo apt install -y temurin-25-jdk
  ```
- [ ] Vérifier : `java -version` doit afficher `25.x`
- [ ] Installer Git et curl :
  ```bash
  sudo apt install -y git curl
  git config --global user.name "Ton Nom"
  git config --global user.email "ton@email"
  ```

Docs : https://adoptium.net/installation/linux/ · https://git-scm.com/downloads/linux

## 6. Récupérer le projet du mod

Ne partage pas le dossier OneDrive avec la VM (Gradle supporte mal les dossiers partagés). Passe par Git :

- [ ] Cloner le dépôt du mod dans la VM, par exemple :
  ```bash
  mkdir -p ~/projets && cd ~/projets
  git clone https://github.com/<ton-compte>/<ton-mod>.git
  cd <ton-mod>
  ```
- [ ] Premier test manuel : `./gradlew runClient` doit ouvrir Minecraft avec le mod chargé

*(Tant que le mod n'a pas de dépôt GitHub, cette étape attend. Claude pourra le créer pour toi.)*

## 7. (Optionnel) Lanceur Minecraft officiel

Utile seulement pour tester le `.jar` final hors environnement de dev, avec ton compte.

- [ ] Télécharger le paquet **Debian/Ubuntu (.deb)** : https://www.minecraft.net/download
- [ ] Installer : `sudo apt install ./Minecraft.deb` depuis le dossier de téléchargement
- [ ] Se connecter avec ton compte Microsoft, installer NeoForge 26.4 (https://neoforged.net/) et déposer le `.jar` du mod dans `mods`

## 8. Installer Claude Code

- [ ] Installer (installeur natif, recommandé, se met à jour tout seul) :
  ```bash
  curl -fsSL https://claude.ai/install.sh | bash
  ```
- [ ] Ouvrir un **nouveau** terminal et vérifier : `claude --version`
- [ ] Diagnostic complet : `claude doctor`
- [ ] Se connecter : lancer `claude` dans le dossier du mod, puis suivre la connexion via le navigateur avec ton compte claude.ai
- [ ] Accepter la confiance du dossier quand Claude Code la demande

Doc : https://code.claude.com/docs/en/setup

## 9. Activer Remote Control

C'est ce qui permet à Claude, depuis le projet, de lancer des commandes dans la VM.

- [ ] Dans le dossier du mod, démarrer le serveur Remote Control et le laisser tourner :
  ```bash
  cd ~/projets/<ton-mod>
  claude remote-control
  ```
  Répondre `y` à « Trust … ? » et à « Enable Remote Control? ». Le terminal affiche une URL (barre d'espace pour un QR code).
- [ ] Vérifier sur https://claude.ai/code que la VM apparaît dans le sélecteur d'environnement, rubrique **Remote Control**
- [ ] (Optionnel) Pour que toutes les sessions interactives se connectent automatiquement : dans `claude`, taper `/config` et activer **Enable Remote Control for all sessions**
- [ ] Si tu fermes le serveur par erreur : `claude remote-control` dans le même dossier reprend les sessions (pendant environ 4 heures)

> Compte Team ou Enterprise : un propriétaire de l'organisation doit d'abord activer Remote Control dans les réglages d'admin Claude Code.

Doc : https://code.claude.com/docs/en/remote-control

## 10. (Optionnel) App Claude de bureau sous Linux

Pas indispensable pour Remote Control, mais pratique. Bêta, Ubuntu 22.04+ ou Debian 12+. **Sans contrôle de l'ordinateur pour l'instant.**

- [ ] Ajouter la clé et le dépôt :
  ```bash
  sudo apt install -y curl gnupg
  sudo curl -fsSLo /usr/share/keyrings/claude-desktop-archive-keyring.asc https://downloads.claude.ai/claude-desktop/key.asc
  gpg --show-keys /usr/share/keyrings/claude-desktop-archive-keyring.asc
  ```
  L'empreinte affichée doit être `31DDDE24DDFAB679F42D7BD2BAA929FF1A7ECACE`.
  ```bash
  echo "deb [arch=amd64,arm64 signed-by=/usr/share/keyrings/claude-desktop-archive-keyring.asc] https://downloads.claude.ai/claude-desktop/apt/stable stable main" | sudo tee /etc/apt/sources.list.d/claude-desktop.list
  sudo apt update && sudo apt install -y claude-desktop
  ```
- [ ] Lancer **Claude** depuis le menu des applications et se connecter
- [ ] Ignorer Cowork dans la VM : il demande la virtualisation imbriquée (KVM), inutile ici

Doc : https://code.claude.com/docs/en/desktop-linux

## 11. Vérification finale

- [ ] `glxinfo -B` montre une accélération 3D (pas `llvmpipe`)
- [ ] `java -version` → 25.x
- [ ] `./gradlew runClient` ouvre le jeu avec le mod
- [ ] `claude remote-control` tourne dans le dossier du mod
- [ ] La VM apparaît sur claude.ai/code sous Remote Control
- [ ] Prendre un **instantané (snapshot)** de la VM dans cet état propre, pour pouvoir y revenir

Ensuite, dis au projet que la VM est prête : Claude pourra y lancer `runClient`, lire `run/logs/latest.log` et les captures d'écran du jeu (`run/screenshots`, touche F2).

## Sources officielles

- Claude Code, installation : https://code.claude.com/docs/en/setup
- Remote Control : https://code.claude.com/docs/en/remote-control
- App de bureau Linux (bêta, sans Computer Use) : https://code.claude.com/docs/en/desktop-linux · annonce : https://claude.com/fr/changelog/claude-desktop-linux-beta
- Temurin sous Linux : https://adoptium.net/installation/linux/
- Ubuntu Desktop : https://ubuntu.com/download/desktop
- VMware Workstation Pro gratuit (usage perso) : https://blogs.vmware.com/workstation/
- VirtualBox : https://www.virtualbox.org/wiki/Downloads
- NeoForge : https://neoforged.net/
