<div align="center">

# 🚪 La Papeterie — Malisis’ Doors

**Ajoutez des portes animées, des trappes, des rideaux et des mécanismes de porte à vos constructions.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.0.1-6C5CE7)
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
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

- Portes animées et coulissantes, variantes décoratives, portes de garage et grandes portes.
- Trappes, rideaux, portes de saloon et autres blocs de construction.
- Porte à champ de force et mécanismes associés.
- **Fabrique à portes** avec une interface de création et de configuration.
- Options de mouvement, temporisation, fermeture automatique, détection et comportement redstone selon le type de porte.
- Possibilité de remplacer le comportement de certaines portes, trappes et barrières vanilla par les variantes animées du mod.

## 📦 Installation

1. Créez une instance **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`malisisdoors-1.0.1.jar`](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases/latest) depuis les [Releases](https://github.com/Bready214/LaPapeterie-MalisisDoors/releases).
3. Placez le JAR dans `mods/`.
4. Pour le multijoueur, installez le mod sur le serveur et les clients avec des versions compatibles.

**Aucune dépendance à MalisisCore n’est déclarée pour ce portage 1.20.1.** Ne confondez pas ce projet avec les anciennes sources Malisis’ Doors pour Minecraft 1.12.2.

## 🎮 Portes et mécanismes

- Interagissez avec les portes en jeu pour les ouvrir ou les fermer, lorsque leur comportement ne les contrôle pas par redstone ou par une autre option.
- Utilisez la **fabrique à portes** pour créer et régler des portes compatibles avec son interface.
- Certaines portes peuvent proposer une interaction par digicode ou des comportements particuliers; consultez leur infobulle et leur interface.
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

## 📄 Crédits et licence

Portage Minecraft 1.20.1 par **Bready**, basé sur le mod original d’**Ordinastie**. Licence **MIT**; consultez le fichier de licence du dépôt et conservez les avis de copyright lors de toute redistribution.
