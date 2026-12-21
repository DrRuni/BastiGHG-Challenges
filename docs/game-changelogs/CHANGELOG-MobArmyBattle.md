# MobArmyBattle Changelog

## [1.7.5] - Bug Fix Release

### Fixed
- Fixed outdated arena world references after world regeneration.
- Arena spawn locations are now correctly reloaded after a complete world reset, allowing mob waves to start normally.

---

## [1.7.4] - Update Release

### Changed
- Switched the Nether portal system to vanilla portal searching and creation
- Removed custom portal registration and storage of portal connections
- Preserved the assignment of red and blue team worlds
- Adapted portal handling and world transitions to the centralized Core management

### Fixed
- Fixed build protection in the MobArmyBattle lobby
- Fixed various issues with portal connections and world transitions

---

## [1.7.3] - Update Release

### Changed
- Reworked the reset system and integrated it with the central reset management
- Changed the reset command to `/reset gamedata`
- Improved reset menus, buttons, icons, descriptions, and confirmation dialogs
- Revised chat and status messages for reset operations and world regeneration

### Fixed
- **Rejoining:** Players returning from the central lobby during an active event are now teleported to the correct game world
- **Respawn:** Players who die in the MobArmyBattle lobby now respawn in the same lobby
- **Player Data:** Stored player data in the PlayerDataManager is now fully reset during a player reset
- **Player State:** Player states are now correctly restored when rejoining MobArmyBattle after a reset
- **Wave Selection:** Chests in the wave selection area are now emptied during a player reset
- **Scoreboard:** The correct arena scoreboard is now displayed when returning from the central lobby via `/lobby`

### Notes
- Improved reliability of player and world resets
- Optimized player data and player state management

## [1.7.2] - Bug Fix Release

### Changed
- Updated to Paper/Minecraft 26.3

### Fixed
- Fixed player data reset not working when triggered from the central lobby
- Improved player reset handling across different game worlds

## [1.7.1] - Bug Fix Release

### Fixed
- Fixed a major issue with incorrect Cube kill counting
- Cube kills are now correctly tracked and displayed on the scoreboard
- Improved internal kill handling and scoreboard updates

## [1.7.0]

### Added
- German and English language support
- Language selection via `/language`

### Changed
- Reworked scoreboards and removed red score numbers
- Improved texts, titles, and GUIs
- Cleaned up and modernized internal code

### Fixed
- Fixed arena reset issues during active events
- Fixed minor placeholder and display issues

## [1.6.0]

### Added
- Arena selection in the arena settings
- New Ancient City arena

### Changed
- Reworked arena scoreboard
- Arena reset now teleports players back to wave selection
- Improved spawn configuration and arena spawn points
- Updated world structure for Paper/Minecraft 26.x
- Changed the internal ready system from players to teams
- Disabled wave restart functionality

### Fixed
- Fixed arena scoreboard functionality

## [1.5.0]

### Added
- Chest Randomizer
- Spawn order now follows the click order
- Template file system

### Changed
- Improved start countdown and game initialization
- Redesigned arena and lobby
- Disabled mob spawning in lobby and arena

## [1.4.0]

### Added
- Arena world reset
- Offline player support for team scoreboards
- New reset commands:
    - `/reset arena`
    - `/reset lobby`
    - `/reset teamworld`
    - `/reset playerdata`

### Changed
- Restructured file management
- Improved in-game messages and console output
- Improved internal project structure

## [1.3.0]

### Added
- Separate arena world independent of the lobby
- Foundation for additional arenas
- Team Equipment GUI for event equipment

### Changed
- Reworked lobby and arena world management
- Improved teleportation and respawn handling
- Updated Resume functionality for separate worlds
- Improved sound handling

### Fixed
- Fixed sound-related issues
- Fixed teleportation issues between lobby and arena
- Fixed Resume and respawn issues
- Various minor bug fixes

## [1.2.0]

### Added
- WorldSettings system
- Extended arena compass options

### Changed
- Improved arena reset functionality
- Improved GUIs and internal code organization
- Updated compatibility for Paper/Minecraft 26.1

### Fixed
- Fixed various game flow and settings issues

## [1.1.0]

### Added
- Welcome message
- Additional breakable items in the arena

### Changed
- Improved KeepInventory handling during world regeneration
- Reworked spawn points
- Extended Resume functionality
- Improved game reset system
- Introduced more stable scoreboard logic
- Improved console logging

### Fixed
- Fixed Nether portal generation
- Various minor bug fixes