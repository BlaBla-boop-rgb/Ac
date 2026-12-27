# AC Test

Fabric-Client-Mod für Minecraft Java 26.3. Menü im Spiel: `/pvp`

## Bauen

GitHub baut die Mod nach jedem Hochladen selbst: **Actions** → neuester Lauf → unten bei **Artifacts** `Test-Mod` herunterladen. In der Zip liegt die fertige Jar für den `mods`-Ordner.

Am PC (Java 25): `gradlew.bat build`, die Jar liegt dann in `build/libs`.

Die Versionsnummer der Mod steht in `gradle.properties` (`version=`).
