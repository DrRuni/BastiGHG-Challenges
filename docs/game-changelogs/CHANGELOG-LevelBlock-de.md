# LevelBlock Changelog

## [1.0.0] - Stable Release

### Geändert
- Portal-System auf Vanilla-Portalsuche und -erstellung umgestellt
- Portal- und Weltwechsel an die zentrale Core-Verwaltung angepasst
- WorldBorder wird nur noch während einer laufenden Challenge angezeigt

### Behoben
- Fehlerhafte Portalverbindungen und unerwünschte Portalneuerstellung behoben
- Respawn an Betten nahe der WorldBorder korrigiert
- Individuelle Blickrichtung bleibt beim Teleportieren zur Startposition erhalten

### Hinweise
- Erste stabile Version von LevelBlock!

---

## [0.9.2] - Beta Update

### Geändert
- Reset-System überarbeitet und an die zentrale Reset-Verwaltung angepasst
- Reset-Befehl auf `/reset gamedata` geändert
- Reset-Menüs, Buttons, Symbole, Beschreibungen und Bestätigungsdialoge verbessert
- Chat- und Statusmeldungen bei Reset-Vorgängen und der Neugenerierung von Spielwelten überarbeitet
- Zurücksetzen von Spielerdaten und Spieldaten besser aufeinander abgestimmt

### Behoben
- **Respawn:** Fehler bei der Verwendung von Respawnankern im Nether behoben
- **Lobby-Logo:** Unerwünschte Logo-Anzeige beim Wechsel zwischen Oberwelt und Nether behoben

### Hinweise
- Verbesserte Zuverlässigkeit bei Spieler- und Welt-Resets

## [0.9.1] - Beta-Fehlerbehebungen

### Geändert
- Auf Paper/Minecraft 26.3 aktualisiert

### Behoben
- Fehler behoben, durch den ein vollständiger Reset die spielspezifische Reset-Funktion nicht ausführte
- Reset-Verarbeitung und Synchronisierung des Spielstatus verbessert

## [0.9.0] - Beta

### Hinzugefügt
- Multiworld-Unterstützung für Oberwelt, Nether und End
- LevelBlock-Fortschritt im Nether und End
- Eigene Verwaltung der Netherportale
- Rückkehr durch Portale zu bereits freigeschalteten Bereichen der Oberwelt

### Geändert
- Aktualisierung der Weltgrenze nach Portalreisen und Höhenänderungen verbessert
- Verwaltung der Multiworld-Daten verbessert

### Behoben
- Fehler behoben, durch den Portale Spieler fälschlicherweise in den normalen Vanilla-Nether teleportierten
- Anzeigeprobleme der Weltgrenze nach Dimensionswechseln behoben

## [0.8.0]

### Hinzugefügt
- Integration in BastiGHG Challenges – Fan Project
- Spielauswahl und Laden über die zentrale Lobby
- Menü für Spieleinstellungen
- Reset-Abstimmungssystem
- Dauerhaft gespeicherter Spielfortschritt
