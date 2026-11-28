# Beleg- und Rechnungsdaten als Wanduhrzeit

Stand: 28.11.2026

## Entscheidung

Datum und Uhrzeit eines Belegs sowie das Datum einer Rechnungszeile sind
Angaben, wie sie auf dem Papier stehen. Sie werden als „Wanduhrzeit“
gespeichert: Die Epochen-Millisekunden entsprechen dem gedruckten Datum samt
Uhrzeit, gelesen als UTC. Die Zeitzone des Handys spielt weder beim Speichern
noch beim Anzeigen eine Rolle.

- Einziger Zugang ist `domain/WallClock.kt`. `ReceiptEntity.occurredAt` und
  `StatementLineEntity.occurredOn` dürfen nie mit `ZoneId.systemDefault()`
  umgerechnet werden.
- Echte Zeitpunkte wie `createdAt`, `updatedAt` oder `exportedAt` bleiben
  Instants und sind von dieser Regel nicht betroffen.

## Grund

Bis Datenbankversion 8 wurden diese Werte als Instant in der Zeitzone
gespeichert, in der sich das Handy bei der Erfassung befand, und in der
jeweils aktuellen Zeitzone wieder angezeigt. Ein in Ägypten erfasster Beleg
von 19:42 erschien zu Hause als 18:42. Belege ohne Uhrzeit (00:00) und alle
Rechnungsdaten rutschten auf den Vortag – in der Anzeige, in CSV und PDF und
im Datumsvergleich des Abgleichs.

## Umstellung vorhandener Daten

Die Zeitzone der Erfassung wurde nie gespeichert. Migration 8 → 9 verfährt
deshalb so:

- Belege behalten Datum und Uhrzeit, die das Gerät im Moment des Updates
  anzeigt. War ein Wert schon verschoben, bleibt er verschoben und muss bei
  Bedarf von Hand korrigiert werden.
- Rechnungsdaten trugen nie eine Uhrzeit und waren immer eine lokale
  Mitternacht. Sie werden auf die nächstgelegene Mitternacht gesetzt; damit
  ist der gedruckte Kalendertag wiederhergestellt.

## Austauschformate

- `.billcheck` trägt ab jetzt Formatversion 3, CSV die Kennung `3`.
- Dateien der Version 2 bleiben importierbar. Ihre Daten werden beim Import
  wie in der Migration umgerechnet, mit der Zeitzone des importierenden Geräts.

## Regressionstests

- `WallClockTest`: Unabhängigkeit von der Gerätezeitzone, Umrechnung alter
  Instants, Wiederherstellung alter Rechnungstage.
- `BillCheckMigrationTest.migration8To9FreezesReceiptTimesAndRestoresStatementDays`.
