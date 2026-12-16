# CobbleGalaxy Tools – Client-Mod

Fabric-Client-Mod für **Minecraft 1.21.1 + Cobblemon 1.7.x** (CobbleGalaxy-Modpack).

## Bauen (einmalig)

1. **Java 21 (JDK)** installieren, z. B. von https://adoptium.net (Temurin 21).
2. Diesen Ordner entpacken, darin ein Terminal öffnen und ausführen:
   - Windows: `gradlew.bat build`
   - Mac/Linux: `./gradlew build`
3. Beim ersten Mal lädt Gradle Minecraft + Fabric herunter (dauert einige Minuten).
4. Fertige Mod: `build/libs/cobblegalaxy-tools-1.0.0.jar`
   (nicht die Datei mit `-sources` im Namen).
5. Die `.jar` in den `mods`-Ordner deiner CobbleGalaxy-Instanz kopieren
   (CurseForge/Modrinth: Instanz → Rechtsklick → Ordner öffnen → `mods`).

## Funktionen

### 1. Hotkey-Befehle
- Taste festlegen: **Optionen → Steuerung → Tastenbelegung → „CobbleGalaxy Tools“** (Hotkey-Befehl 1–9).
- Befehl festlegen: `/cgt key 1 /pc` (mit `/` = Befehl, ohne `/` = Chatnachricht)
- Übersicht: `/cgt keys` · Leeren: `/cgt key 1 clear`
- Eingebaute Sperre: höchstens ein Befehl pro 0,5 s (gegen Spam-Kicks).

### 2. Hunt-Alarm & Ball-Hervorhebung
Hunts eintragen (Pokémon + verlangter Ball):
```
/cgt hunt add pikachu ultra_ball
/cgt hunt add "mr. mime" great_ball
/cgt hunt add glumanda any        (beliebiger Ball)
/cgt hunt list | remove <pokemon> | clear
```
Beim Ball hilft die **Tab-Taste** mit Vorschlägen. Pokémon-Namen funktionieren
englisch (`charmander`) oder so, wie dein Spiel sie anzeigt (`Glumanda`).

**In der Nähe:** Taucht ein wildes Hunt-Pokémon im Umkreis auf, kommt eine Chat-Meldung
mit Entfernung, Richtung und Koordinaten plus Ton; oben links steht eine Liste.
- `/cgt alert on|off` · `/cgt alert radius 64` · `/cgt alert sound false`

**Im Kampf:** Kämpfst du gegen ein Hunt-Pokémon, erscheint oben ein Banner mit dem
verlangten Ball, der Ball wird in der **Hotbar** und im **Inventar** grün umrandet,
und du wirst gewarnt, wenn du keinen davon dabeihast.

Einstellungen werden in `config/cgtools.json` gespeichert.

## Hinweise
- Der Alarm sieht nur Pokémon, die dein Client geladen hat (Sichtweite des Servers).
- Cobblemon-Daten werden zur Laufzeit gelesen. Falls ein Cobblemon-Update etwas ändert,
  stürzt nichts ab, die Hunt-Erkennung bleibt dann aber still (Hinweis im Log `cgtools`).
