<div align="center">

# 🚪 La Papeterie — Malisis’ Doors

**Ajoutez des portes animées, des trappes, des rideaux et des mécanismes de porte à vos constructions.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.1.0-6C5CE7)
![Licence](https://img.shields.io/badge/licence-MIT-blue)

Portage pour Minecraft 1.20.1 du mod Malisis’ Doors original d’Ordinastie. **Ce dépôt est bien la version 1.20.1, pas les anciennes sources 1.12.2.**

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Portes et mécanismes](#-portes-et-mécanismes)
- [Configuration](#-configuration)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [Mods de la suite La Papeterie](#-mods-de-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

- Portes animées et coulissantes, variantes décoratives, portes de garage et grandes portes.
- Portes en 3D avec textures 64x64 : portes d'entrée, intérieure, vitrée, d'immeuble et de chalet, ainsi que les portes vanilla et celles du mod.
- Trappes, rideaux, portes de saloon et autres blocs de construction.
- **Toquer** aux portes (touche K), **clé de porte** pour les verrouiller (touche J ou clic droit avec la clé) et **sonnette** murale.
- Porte à champ de force et mécanismes associés.
- **Fabrique à portes** avec une interface de création et de configuration.
- Options de mouvement, temporisation, fermeture automatique, détection et comportement redstone selon le type de porte.
- Possibilité de remplacer le comportement de certaines portes, trappes et barrières vanilla par les variantes animées du mod.

## 📦 Installation

1. Créez une instance **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`lapapeterie_malisisdoors-1.1.0.jar`](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases/latest) depuis les [Releases](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases).
3. Placez le JAR dans `mods/`.
4. Pour le multijoueur, installez le mod sur le serveur et les clients avec des versions compatibles.

**Aucune dépendance à MalisisCore n’est déclarée pour ce portage 1.20.1.** Ne confondez pas ce projet avec les anciennes sources Malisis’ Doors pour Minecraft 1.12.2.

## 🎮 Portes et mécanismes

- Interagissez avec les portes en jeu pour les ouvrir ou les fermer, lorsque leur comportement ne les contrôle pas par redstone ou par une autre option.
- Utilisez la **fabrique à portes** pour créer et régler des portes compatibles avec son interface.
- Certaines portes peuvent proposer une interaction par digicode ou des comportements particuliers; consultez leur infobulle et leur interface.
- **Toquer** : visez une porte et appuyez sur **K** (portes en fer comprises).
- **Clé de porte** (2 pépites de fer + 1 pépite d'or) : clic droit sur une porte sans serrure pour tailler la clé, ou sur une porte dont vous avez déjà la clé pour en faire un double. Ensuite, clic droit avec la clé ou touche **J** (clé dans l'inventaire) pour verrouiller ou déverrouiller. Une porte verrouillée ne s'ouvre plus, ni à la main, ni par détection, redstone ou digicode.
- **Sonnette** (bouton en pierre + redstone + pépite d'or) : se pose sur un mur et sonne au clic droit.
- Dans la fabrique, en mode « Modifier », les réglages de la porte placée sont repris comme point de départ.
- Les blocs multiblocs doivent être placés et conservés conformément à leur structure en jeu.

## ⚙️ Configuration

Le mod propose une configuration commune Forge :

| Option | Défaut | Effet |
|---|---:|---|
| `modifyVanillaDoors` | `true` | Active le remplacement des portes, trappes et barrières vanilla placées par leurs copies animées. |

Le fichier est créé par Forge au premier lancement. Les réglages de portes individuelles se font dans les interfaces correspondantes.

## 🛠️ Compiler depuis les sources

Prérequis : **JDK 17**.

```bash
# Windows
./gradlew.bat build

# Linux / macOS
./gradlew build
```

Le JAR est généré dans `build/libs/`.

## 🧩 Mods de la suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets sont indépendants; consultez chaque dépôt pour connaître ses dépendances.

| Mod | Auteur | Description |
|---|---|---|
| [Économie](https://github.com/Yahiito/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires et distributeurs. |
| [Véhicules](https://github.com/Yahiito/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, amendes et cartes grises. |
| [NoCraft](https://github.com/Yahiito/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [EssentialsX](https://github.com/Yahiito/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [WorldGuard](https://github.com/Yahiito/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |
| [ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Formes et éléments de construction architecturale. |
| [Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [CinemaTV](https://github.com/Bready214/LaPapeterie-CinemaTV) | Bready | Écrans, médias et équipements de cinéma. |
| [ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Des citoyens MineColonies avec mémoire et interactions. |
| [Electricity Age](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Réseaux et machines électriques pour Create. |
| [FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Routes et marquages routiers. |
| [Malisis’ Doors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de portes et mécanismes animés. |
| [MinePhone](https://github.com/Bready214/LaPapeterie-MinePhone) | Bready | Téléphone, applications et services en jeu. |
| [PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage. |
| [EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Correctif client des lignes de debug d’Earth Platform. |

## 📄 Crédits et licence

Portage Minecraft 1.20.1 par **Bready**, basé sur le mod original d’**Ordinastie**. Licence **MIT**; consultez le fichier de licence du dépôt et conservez les avis de copyright lors de toute redistribution.
