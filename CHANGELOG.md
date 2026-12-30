# 1.2.0
- Salts für 18 Struktur-Sets statt nur für vergrabene Schätze.
- Funde anderer Strukturen werden per Knopf eingetragen.
- Passt der Vanilla-Salt, wird das sofort gemeldet.

# 1.1.0 (Minecraft 26.4)

## Behoben
- Der Salt-Solver konnte nie ein Ergebnis liefern. Er prüft jetzt alle 2^32 Salts mit der Vanilla-Formel.
- Gesammelte Treasures kamen wegen eines falschen Schlüssels nicht beim Solver an.
- Nur noch Truhen auf Chunk-Position 9/9 zählen als Buried Treasure.
- Vorhersagen werden berechnet statt gewürfelt (ohne Biom-Check).

## Geändert
- Portiert auf Minecraft 26.4 (Java 25, Mojang-Namen). Die Einfg-Taste ist in den Steuerungsoptionen änderbar.
- Entfernt: Erz-Funktionen, ESP-Schalter und der leere Renderer.
- GitHub-Workflow zum Bauen und Veröffentlichen.
