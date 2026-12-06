<div align="center">

# 🚪 La Papeterie — Malisis’ Doors

**Ajoutez des portes animées, des trappes, des rideaux et des mécanismes de porte à vos constructions.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.3.0-6C5CE7)
![Licence](https://img.shields.io/badge/licence-MIT-blue)

Portage pour Minecraft 1.20.1 du mod Malisis’ Doors original d’Ordinastie. **Ce dépôt est bien la version 1.20.1, pas les anciennes sources 1.12.2.**

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Prise en main](#-prise-en-main)
- [Commandes et configuration](#-commandes-et-configuration)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [La suite La Papeterie](#-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

### 🚪 Portes
- Portes animées pour toutes les essences vanilla (chêne, sapin, bouleau, acajou, acacia, chêne noir, palétuvier, cerisier, bambou, carmin, biscornu) et en fer.
- Portes vitrées coulissantes en bois et en fer, porte shoji, porte de saloon (battante dans les deux sens).
- Portes décoratives : porte de prison, de laboratoire, d'usine, renforcée, médiévale, porte cochère.
- Portes en 3D : porte d'entrée, intérieure, vitrée, d'immeuble et de chalet, avec poignées et gonds en relief.
- **Grandes doubles portes** multiblocs (chêne, sapin, bouleau, acajou, acacia, chêne noir, fer, fer rouillé).
- **Porte hi-tech** coulissante sur plusieurs blocs.
- **Porte personnalisée** : apparence et mouvement réglés dans l'assembleur de portes.

### 🚗 Portes de garage
- 6 modèles 3D animés : sectionnelle, à hublots, vitrée, en bois, basculante et rideau métallique (détails plus bas).
- Colonnes juxtaposées qui forment une seule porte large, commande uniquement par redstone, vitres réellement transparentes.

### 🪟 Trappes, portillons et rideaux
- Trappes animées pour toutes les essences et en fer, **trappe coulissante**, **trappe rouillée** à poignée et **échelle rouillée**.
- Portillons animés pour toutes les essences et **portillon camouflé** (prend l'apparence d'un bloc).
- **Rideaux** dans les 16 couleurs.

### 🔒 Sécurité et accès
- **Clé de porte** pour verrouiller et déverrouiller (clic droit ou touche J), avec doubles de clé.
- **Digicode** sur les portes qui le proposent.
- **Toquer** aux portes (touche K) et **sonnette** murale.
- **Champ de force** créé avec son contrôleur.

### ⚙️ Mécanismes
- **Assembleur de portes** : interface de création et de modification (reprend les réglages d'une porte posée).
- Réglages par porte : mouvement, vitesse, temporisation, fermeture automatique, détection des joueurs et comportement redstone.
- Remplacement optionnel des portes, trappes et portillons vanilla placés par leurs versions animées (`modifyVanillaDoors`).

### 🖼️ Textures
- Textures 64x64 par défaut, et dessinées pour chaque niveau de La Papeterie - Qualité (16 à 512 px, plus Réaliste pour les portes 3D et de garage).

## 📦 Installation

1. Créez une instance **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`lapapeterie_malisisdoors-1.3.0.jar`](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases/latest) depuis les [Releases](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases).
3. Placez le JAR dans `mods/`.
4. Pour le multijoueur, installez le mod sur le serveur et les clients avec des versions compatibles.

**Aucune dépendance à MalisisCore n’est déclarée pour ce portage 1.20.1.** Ne confondez pas ce projet avec les anciennes sources Malisis’ Doors pour Minecraft 1.12.2.

## 🎮 Prise en main

- Interagissez avec les portes en jeu pour les ouvrir ou les fermer, lorsque leur comportement ne les contrôle pas par redstone ou par une autre option.
- Utilisez la **fabrique à portes** pour créer et régler des portes compatibles avec son interface.
- Certaines portes peuvent proposer une interaction par digicode ou des comportements particuliers; consultez leur infobulle et leur interface.
- **Toquer** : visez une porte et appuyez sur **K** (portes en fer comprises).
- **Clé de porte** (2 pépites de fer + 1 pépite d'or) : clic droit sur une porte sans serrure pour tailler la clé, ou sur une porte dont vous avez déjà la clé pour en faire un double. Ensuite, clic droit avec la clé ou touche **J** (clé dans l'inventaire) pour verrouiller ou déverrouiller. Une porte verrouillée ne s'ouvre plus, ni à la main, ni par détection, redstone ou digicode.
- **Sonnette** (bouton en pierre + redstone + pépite d'or) : se pose sur un mur et sonne au clic droit.
- Dans la fabrique, en mode « Modifier », les réglages de la porte placée sont repris comme point de départ.
- Les blocs multiblocs doivent être placés et conservés conformément à leur structure en jeu.

### 🚗 Portes de garage

Une porte de garage est une colonne de blocs posés les uns sur les autres ; plusieurs colonnes côte à côte forment une seule porte large. Elle s’ouvre **uniquement à la redstone** (levier, bouton, capteur…). Elle se pose côté rue : le tablier se range vers l’intérieur (Maj + clic pour inverser). Elle est fixée contre la face intérieure de l’ouverture, comme une vraie porte.

| Porte | Mouvement | Recette (×6) |
|---|---|---|
| Porte de garage sectionnelle | panneaux blancs rainurés qui montent dans un rail vertical, prennent la courbe et filent sous le plafond | 5 lingots de fer + colorant blanc |
| Porte de garage à hublots | sectionnelle anthracite, un hublot rond vitré sur le panneau du haut | 4 lingots de fer + vitre + colorant gris |
| Porte de garage vitrée | sectionnelle à cadre aluminium noir, chaque panneau vitré | 2 lingots de fer + 4 vitres |
| Porte de garage en bois | sectionnelle en lames de cèdre, rangée de fenêtres à croisillon en haut | 5 planches + vitre |
| Porte de garage basculante | tablier d’une pièce à nervures : le haut glisse dans un rail, le bas bascule vers l’extérieur puis se range (débordante) | 5 lingots de fer + colorant jaune |
| Rideau métallique | lames d’aluminium qui s’enroulent dans un coffre, entre deux coulisses | 4 lingots de fer + 2 barreaux de fer |

- Modèles 3D : épaisseur du tablier, charnières et galets visibles côté garage, rails et courbe (sectionnelles), rail haut et bras (basculante), coffre, lame finale et coulisses (rideau). Les rails ne sont dessinés que sur les deux côtés extérieurs de la porte.
- Animation adoucie (démarrage et arrêt progressifs), d’environ 0,7 s par bloc de hauteur ; on peut inverser le mouvement en cours de route.
- **Les vitres sont vraiment transparentes** (rendu translucide) : on voit à travers les hublots, la porte vitrée et les fenêtres de la porte en bois.
- Les sectionnelles et la basculante se rangent sous le plafond : prévoyez un bloc d’air au-dessus de la hauteur de la porte, côté garage.
- Textures dessinées pour chaque niveau de qualité (16 à 512 px et Réaliste avec usure, rayures et rouille) par ery_low : 16 px
low : 32 px
défaut : 64 px
high : 128 px
very_high : 256 px
ultra : 512 px
realistic : 512 px.

## 💬 Commandes et configuration

Le mod n'ajoute aucune commande : les portes et mécanismes se règlent dans leurs interfaces en jeu.

Le mod propose une configuration commune Forge :

| Option | Défaut | Effet |
|---|---:|---|
| `modifyVanillaDoors` | `true` | Active le remplacement des portes, trappes et barrières vanilla placées par leurs copies animées. |

Le fichier est créé par Forge au premier lancement. Les réglages de portes individuelles se font dans les interfaces correspondantes.

### 🖼️ Qualité des textures

**Niveau Réaliste (portes 3D)** : `REAL=1 node tools/gen_realistic_doors.js` redessine chaque porte en 512x512 directement, sans agrandir l’image 64. Ça donne des biseaux continus, des fibres et pores du bois, de la tôle brossée, des rivets bombés et une laque « peau d’orange ». Les poignées, barres et gonds deviennent de vrais cylindres à 8 faces. Les fichiers vont dans `lapapeterie_quality/realistic/` (textures + OBJ) et sont utilisés quand La Papeterie - Qualité est réglé sur Réaliste.

Les textures sont en **64x64 par défaut** (qualité Moyenne). Avec [La Papeterie - Qualité](https://github.com/Yahiito/LaPapeterie-Qualite), chaque joueur choisit la qualité de ce mod : très basse (16x16), basse (32x32), moyenne (64x64), haute (128x128), très haute (256x256) ou ultra (512x512).
Les textures d'origine sont gardées dans `src/main/resources/lapapeterie_quality/very_low/` (16x16) et `low/` (32x32) ; une texture faite à la main pour un niveau se range dans `lapapeterie_quality/<niveau>/assets/...`. Les autres niveaux sont générés par La Papeterie - Qualité.
Pour repasser une texture ajoutée en 64x64 : `java tools/Upscale64.java .` (l'original est sauvegardé automatiquement dans le bon niveau).

## 🛠️ Compiler depuis les sources

Prérequis : **JDK 17**.

```bash
# Windows
./gradlew.bat build

# Linux / macOS
./gradlew build
```

Le JAR est généré dans `build/libs/`.

## 🧩 La suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets restent indépendants : leurs dépendances sont indiquées dans chaque dépôt.

| Mod | Auteur | Description |
|---|---|---|
| [La Papeterie - ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Portage 1.20.1 d'ArchitectureCraft : toits, colonnes, arches, fenêtres, escaliers… |
| [La Papeterie - Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [La Papeterie - CinemaTV](https://github.com/Bready214/LaPapeterie-CinemaTV) | Bready | Écrans de cinéma et télévisions avec un OS intégré et un navigateur web. |
| [La Papeterie - ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Citoyens MineColonies vivants : discussions par IA, mémoire, affinité. |
| [La Papeterie - EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Masque les lignes de debug d'Earth Platform quand l'écran F3 est fermé. |
| [La Papeterie - Économie](https://github.com/Yahiito/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires avec code, distributeurs. |
| [La Papeterie - Electricity](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Électricité réaliste : volts, ampères, câbles, générateurs, batteries et machines. |
| [La Papeterie - EssentialsX](https://github.com/Yahiito/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [La Papeterie - FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Portage 1.20.1 de FlenixRoads : routes à hauteur variable, peintures au sol, trottoirs. |
| [La Papeterie - MalisisDoors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de MalisisDoors : portes animées et coulissantes, rideaux, digicode… |
| [La Papeterie - MinePhone](https://github.com/Bready214/LaPapeterie-MinePhone) | Bready | Téléphones fonctionnels : carte SIM, appels, messages, photos, store d'applications, MineChats. |
| [La Papeterie - MTR](https://github.com/Yahiito/LaPapeterie-MTR) | Yahiito | Addon Minecraft Transit Railway : rails tout droit et rapides, styles de voie, rames, écrans et annonces de gare. |
| [La Papeterie - NoCraft](https://github.com/Yahiito/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [La Papeterie - PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage (taille, carrure, tête, couleur, nom RP). |
| [La Papeterie - Qualité](https://github.com/Yahiito/LaPapeterie-Qualite) | Yahiito | Un seul écran pour choisir la qualité des textures de chaque mod, de 16x16 à 512x512. |
| [La Papeterie - Temps](https://github.com/Yahiito/LaPapeterie-Temps) | Yahiito | Calendrier du monde, heure et saisons. |
| [La Papeterie - Véhicules](https://github.com/Yahiito/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, avis de contravention, cartes grises. |
| [La Papeterie - WorldGuard](https://github.com/Yahiito/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |

## 📄 Crédits et licence

Portage Minecraft 1.20.1 par **Bready**, basé sur le mod original d’**Ordinastie**. Licence **MIT**; consultez le fichier de licence du dépôt et conservez les avis de copyright lors de toute redistribution.
