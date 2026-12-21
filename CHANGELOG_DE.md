# Changelog

## [1.2.0] - Feature Stable Release

- ALL Gamesettingsgui
- ALL /optionen, /options /gamesetting /settings öffnet Gamesettingsgui
- ALL /worldsettings öffnet worldsettingsgui
- ALL Reset Data u World in Gamesettings verschoben
- All Grafische verbesserung der Game u Worldsettings + deren Beschriftungen + einheitl Farben
- ALL Challesgesmain einheitl. gestaltet
- CR Difficultsystem mit mobauswahl je grad
- CR Respawnlogic add
- CR gamadate vereinfacht
- Zentral Timerdisplay angelegt





## Challenge-Changelogs

- ⚔️ [MobArmyBattle](docs/game-changelogs/CHANGELOG-MobArmyBattle-de.md)
- 🌍 [LevelBorder](docs/game-changelogs/CHANGELOG-LevelBorder-de.md)
- 🧩 [LevelBlock](docs/game-changelogs/CHANGELOG-LevelBlock-de.md)
- 🎲 [ChunkRandomizer](docs/game-changelogs/CHANGELOG-ChunkRandomizer-de.md)

---

## [1.1.3] - Kompatibilitätsupdate

### Enthaltene Spiele
- ⚔️ **MobArmyBattle v1.7.5**
- 🌍 **LevelBorder v1.2.3**
- 🧩 **LevelBlock v1.0.0 Stable**
- 🎲 **ChunkRandomizer v0.8.2 Beta**

### Geändert
- Kompatibilität auf Paper/Minecraft 26.4.1 aktualisiert

### Behoben
- **MobArmyBattle:** Veraltete Weltreferenzen nach einem vollständigen Welt-Reset behoben, die den Start der Mob-Wellen verhinderten.

---


## [1.1.2] - Update-Release

### Enthaltene Challenges
- ⚔️ **MobArmyBattle v1.7.4**
- 🌍 **LevelBorder v1.2.3**
- 🧩 **LevelBlock v1.0.0 Stable**
- 🎲 **ChunkRandomizer v0.8.2 Beta**

### Geändert
- **Core:** Nachtsicht-Verwaltung für alle Challenges zentralisiert
- **Core:** Portal- und Weltwechsel zwischen Oberwelt, Nether und End überarbeitet
- **Core:** Portalverwaltung der Challenges zentralisiert und zugehörige Klassen in den Core verlagert
- **Alle Challenges:** Netherportale nutzen jetzt die Vanilla-Portalsuche und -erstellung; eine eigene Speicherung von Portalverbindungen ist nicht mehr notwendig
- **LevelBlock:** Auf **v1.0.0 Stable** aktualisiert – erste stabile Version der Challenge

### Behoben
- **Alle Challenges:** Verschiedene Fehler bei Portalverbindungen und Weltwechseln behoben
- **MobArmyBattle:** Bauschutz in der MobArmyBattle-Lobby korrigiert
- **LevelBlock:** Fehlerhafte Portalverbindungen und ungewollte Portalneuerstellung beim Rückweg aus dem Nether behoben
- **LevelBlock:** WorldBorder-Anzeige bei nicht gestarteter Challenge deaktiviert
- **LevelBlock:** Respawn an Betten nahe der WorldBorder korrigiert
- **LevelBlock:** Individuelle Blickrichtung der Spieler bleibt bei der Teleportierung zur Startposition erhalten
- **Core:** Nachtsicht-Probleme bei Weltwechseln, Respawns, Challenge-Wechseln und Resets behoben

### Hinweise
- Verbesserte Zuverlässigkeit der Portalverwaltung und Weltwechsel
- Optimierte Welt- und Spieleinstellungen

---

## [1.1.1] - Update-Release

### Enthaltene Challenges
- ⚔️ **MobArmyBattle v1.7.3**
- 🌍 **LevelBorder v1.2.2**
- 🧩 **LevelBlock v0.9.2 Beta**
- 🎲 **ChunkRandomizer v0.8.1 Beta**

### Hinzugefügt
- Neuer Befehl `/reset` zur Anzeige der verfügbaren Reset-Funktionen
- **FileManager 2.0:** Überarbeitetes Dateiverwaltungssystem, das Änderungen an Projektdateien erkennt, statt sich ausschließlich auf Dateiversionen zu verlassen
- Neue Schutzmechanismen für Konfigurationsdateien, um gespeicherte Spielstände und Einstellungen vor unbeabsichtigten Änderungen zu schützen

### Geändert
- Reset-Befehle vereinheitlicht: `/reset gamedata` ersetzt die bisherigen spielspezifischen Reset-Befehle
- Reset-System aller Challenges weiter überarbeitet und vereinheitlicht
- Beschriftungen, Symbole, Bestätigungen und Chatmeldungen beim Zurücksetzen verbessert
- Reset-Funktionen und Verwaltung der Spielerdaten optimiert

### Behoben
- **MobArmyBattle:** Fehler beim Wiedereintritt in laufende Spiele, beim Respawn und bei der Scoreboard-Anzeige behoben
- **MobArmyBattle:** Spieler-Reset und Bereinigung gespeicherter Spielerdaten verbessert
- **LevelBorder:** Fehler bei der Portalregistrierung und beim Zurücksetzen der Weltgrenze behoben
- **LevelBorder & LevelBlock:** Respawnanker im Nether korrigiert und unerwünschte Lobby-Logo-Anzeigen entfernt
- **ChunkRandomizer:** Mob-Spawning korrigiert, sodass Mobs auch in Wasser-Chunks zuverlässig erscheinen

### Hinweise
- Weitere Verbesserungen der Stabilität und Zuverlässigkeit des Reset-Systems

---

## [1.1.0] - Feature-Update

### Enthaltene Challenges
- ⚔️ **MobArmyBattle v1.7.2**
- 🌍 **LevelBorder v1.2.1**
- 🧩 **LevelBlock v0.9.1 Beta**
- 🎲 **ChunkRandomizer v0.8.0 Beta** (NEU)

### Hinzugefügt
- ChunkRandomizer v0.8 Beta als viertes Challenge-Game integriert
- Automatische Speicherung der Spielerdaten zur Absicherung bei Serverabstürzen
- Verbesserte Wiederherstellung von Spielerdaten nach Serverabstürzen
- Neue Befehle `/chunkrandomizer reset` und `/chunkrandomizer reset world`

### Geändert
- Zentrale Spiel-, Welt- und Reset-Verwaltung für ChunkRandomizer erweitert
- Speicherung von Spielerdaten und Wiederherstellung des Spielstands verbessert
- Welteinstellungen und Reset-Abstimmung für ChunkRandomizer erweitert

### Behoben
- Zuverlässigkeit beim Zurücksetzen von Welten und Spielerdaten verbessert

---

## [1.0.1] - Update Release

### Enthaltene Challenges
- ⚔️ **MobArmyBattle v1.7.2**
- 🌍 **LevelBorder v1.2.1**
- 🧩 **LevelBlock v0.9.1 Beta**

### Geändert
- Aktualisiert auf Paper/Minecraft 26.3
- Reset-System für alle Challenges überarbeitet
- Spielerinventare werden beim Zurücksetzen der Spielerdaten geleert
- Spieler werden beim Betreten einer Challenge oder bei der Rückkehr in die zentrale Lobby automatisch in den Überlebensmodus versetzt
- Warnhinweise zum Verlust des Inventarinhalts bei Reset-Bestätigungen hinzugefügt

### Behoben
- **MobArmyBattle:** Spieler-Reset aus der zentralen Lobby korrigiert
- **LevelBorder:** Fehler bei der flüssigen Erweiterung der Weltgrenze und der falschen Startgröße (3×3) nach einem Reset behoben
- **LevelBorder:** Scoreboard-Probleme behoben; das Scoreboard ist jetzt standardmäßig ausgeblendet und kann über eine INFO-Option eingeblendet werden
- **LevelBorder:** Übersetzungsfehler bei Reset-Abstimmungen behoben
- **LevelBorder & LevelBlock:** Ein vollständiger Reset führt jetzt die spielspezifischen Reset-Funktionen korrekt aus

### Hinweise
- Zuverlässigkeit des Reset-Systems und allgemeines Spielverhalten verbessert
- Weitere Verbesserungen am Reset-System sind in Arbeit und werden in v1.0.2 fortgesetzt

---

## [1.0.0] - Stabile Version

### Enthaltene Challenges
- ⚔️ **MobArmyBattle v1.7.1**
- 🌍 **LevelBorder v1.2**
- 🧩 **LevelBlock v0.9**

### Hinzugefügt
- Einheitliche Versionsanzeige für alle Challenges über `plugin.yml`

### Geändert
- WorldSettings in das zentrale Einstellungsmenü integriert
- Verwaltung und Entladen der Spielwelten verbessert
- Menüführung und Integration der Spiele verbessert
- MobArmyBattle auf Version 1.7.1 aktualisiert
- Internen Code bereinigt und veraltete Methoden entfernt

### Behoben
- Probleme beim Entladen von Welten behoben (`canUnload()`)
- Fehler beim Arena-Bauschutz nach dem Wechsel zwischen Challenges behoben
- Positionierungs- und Anzeigeprobleme des Lobby-Logos behoben
- **MobArmyBattle:** Fehlerhafte Cube-Kill-Zählung und Scoreboard-Anzeige korrigiert
- Verschiedene Fehler beim Wechsel zwischen Spielen und der Lobby behoben

### Hinweise
- Erste stabile Version von BastiGHG Challenges

---

## [0.9.9] - Beta

### Enthaltene Challenges
- ⚔️ **MobArmyBattle**
- 🌍 **LevelBorder**
- 🧩 **LevelBlock**

### Hinzugefügt
- Zentrale Reset-Verwaltung für MobArmyBattle mit vier individuellen Reset-Optionen
- Separate Reset-Optionen für Spielfortschritt, Teamwelten, Arenawelt und sämtliche Spielwelten
- Abstimmungsbestätigung für alle Reset-Vorgänge im MobArmyBattle-Reset-Menü
- Anzeige von Details zu Reset-Vorgängen im Abstimmungs-GUI

### Geändert
- Zentrales ResetManagementGUI überarbeitet, um spielspezifische Reset-Optionen zu unterstützen
- Layout, Button-Symbole und Beschreibungen des Reset-Menüs verbessert
- Übersetzungen des Reset-Menüs im zentralen Sprachsystem des Core zusammengeführt
- Teleportierung der Spieler während Welt-Resets verbessert
- Teamwelten werden jetzt mit einem gemeinsamen zufälligen Seed neu generiert
- Abstimmung zwischen den Reset-Managern des Core und von MobArmyBattle verbessert

### Behoben
- Entladen und Neugenerieren von Welten verbessert
- Schutz vor sich überschneidenden Welt-Reset-Vorgängen
- Veraltete und redundante Reset-Methoden entfernt
- Verschiedene kleinere Unstimmigkeiten im Reset-Menü und bei der Anzeige behoben

### Hinweise
- Beta-Version

---

## [0.9.8] - Beta

### Enthaltene Challenges
- ⚔️ **MobArmyBattle**
- 🌍 **LevelBorder**
- 🧩 **LevelBlock**

### Hinzugefügt
- Deutsche und englische Sprachunterstützung im zentralen Plugin und in den einzelnen Challenge-Spielen erweitert
- Sprachabhängige Arenanamen und Beschreibungen für MobArmyBattle
- Zusätzliche Lade- und Statusmeldungen für LevelBorder und LevelBlock

### Geändert
- Sprachsystem für Core, MobArmyBattle, LevelBorder und LevelBlock überarbeitet und vereinheitlicht
- WorldSettings und spielspezifische Einstellungen auf das zentrale Sprachsystem umgestellt
- Sprachverarbeitung für die Arena-Einstellungen von MobArmyBattle verbessert
- Interne Lademeldungen und Statusanzeigen vereinheitlicht
- Mehrere fest im Code hinterlegte Texte durch Spracheinträge ersetzt

### Behoben
- Fehlende oder fehlerhafte Spracheinträge im zentralen WorldSettings-Menü korrigiert
- Fehler behoben, durch den Arenanamen und Beschreibungen trotz ausgewählter englischer Sprache auf Deutsch angezeigt wurden
- Fehlerhafte Sprachausgabe in den Arena-Auswahlmenüs korrigiert
- Verschiedene kleinere Sprach- und Anzeigeprobleme behoben

### Hinweise
- Beta-Version
- Weitere Multiplayer-Tests, Codebereinigungen und Fehlerbehebungen sind vor Version 1.0.0 geplant

---

## [0.9.1] - Beta

### Enthaltene Challenges
- ⚔️ **MobArmyBattle**
- 🌍 **LevelBorder**
- 🧩 **LevelBlock**

### Hinzugefügt
- Zentraler `/info`-Befehl für alle Challenge-Spiele
- Informations-GUI im Spiel mit Spielbeschreibungen, Funktionen und Befehlen
- Spielinformationssystem auf Grundlage der README-Dateien
- Anklickbare `[INFO]`-Nachricht nach Abschluss des Ladevorgangs eines Spiels
- Zentrale Willkommensnachricht beim Betreten der Challenge-Lobby
- Zentraler Weltschutz für die Hauptlobby und die MobArmyBattle-Lobby
- Dauerhafte Nachtzeit in der zentralen Challenge-Lobby

### Geändert
- Einheitliche Verwendung spielspezifischer Farben in Lobby-Anzeigen und Informationsmeldungen
- Game-README-Dateien und Projektdokumentation aktualisiert

### Behoben
- Anzeigefehler des Lobby-Logos nach dem Laden des Resource Packs behoben
- Problem bei der Neuerstellung der Versionsanzeige in der zentralen Lobby behoben

### Hinweise
- Beta-Version
- Weitere Sprachintegration, Bereinigung der Befehle und Multiplayer-Tests vor Version 1.0.0 geplant

---

## [0.9.0] - Beta

### Enthaltene Challenges
- ⚔️ **MobArmyBattle**
- 🌍 **LevelBorder**
- 🧩 **LevelBlock**

### Hinzugefügt
- Zentrale Lobby und Spielauswahl
- Zentrales WorldSettings-System
- Getrennte Spieler- und Spieldaten
- Reset- und Abstimmungssystem
- Lobby-Anzeigen und interaktive Buttons
- Deutsche und englische Sprachunterstützung

### Geändert
- Die einzelnen Challenge-Projekte in einem zentralen Plugin zusammengeführt

### Hinweise
- Beta-Version
- Größere Multiplayer-Tests und zusätzliche Fehlerbehebungen sind vor Version 1.0.0 geplant