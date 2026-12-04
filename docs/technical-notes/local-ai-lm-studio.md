# Lokaler LM-Studio-Endpunkt und Vision-Benchmark

## Verbindung

Bill Check kann einen OpenAI-kompatiblen Endpunkt unabhängig von Gemini
vorbereiten und mit `GET /v1/models` prüfen. Endpunkt, Modell und Benutzername
werden in den Einstellungen eingetragen; die App bringt bewusst keine
Voreinstellung mit (bis v0.4.4 stand dort ein privater Server). Basic- und
Bearer-Authentifizierung sind vorgesehen; das Geheimnis liegt verschlüsselt im
Android Keystore. Ein Verbindungstest über den öffentlichen HTTPS-Endpunkt war
auf dem Android-Emulator einschließlich Modellprüfung erfolgreich. Der
vollständige Adapter verwendet `POST /v1/chat/completions`, Vision-Inhalte als
Data-URL und ein striktes JSON-Schema. Qwen wird mit Temperatur null und ohne
Reasoning-Ausgabe aufgerufen.

Der Teststatus ist nur für die gerade sichtbaren Eingaben gültig. Sobald ein
Verbindungsfeld erneut fokussiert oder bearbeitet wird, verschwindet das alte
Ergebnis. So kann eine frühere Fehlermeldung nicht mit einem noch nicht
ausgelösten Wiederholungstest verwechselt werden.

## Privater Bildtest vom 29.08.2026

25 reale Bilder aus dem privaten Nachbar-Repository wurden ausschließlich über
`127.0.0.1` ausgewertet: 23 Einzelbelege sowie je eine Zwischen- und
Endrechnung. Qwen3.8 27B Q8 mit MTP lieferte 25/25 formal gültige strukturierte
Ergebnisse. Der Median lag bei 10,2 Sekunden; die Rechnungen benötigten 33,5
und 27,2 Sekunden.

Als lokale Gegenprobe diente Gemma 4 31B Q4. Beide Modelle fanden auf den
Rechnungen 15 und 11 Zeilen sowie die richtigen Gesamtsummen. Qwen las jedoch
die sichtbaren Beschreibungen, Beträge und Checknummern wesentlich
zuverlässiger. 22 gedruckte Hotelbelege ließen sich über Checknummer-Endung und
Betrag exakt den von Qwen erkannten Rechnungszeilen zuordnen. Der einzige nicht
zuordenbare Einzelbeleg war ein handschriftlicher Captain Order ohne gedruckte
Gesamtsumme.

## Folgerungen für den Adapter

- Qwen ist der bevorzugte lokale Vision-Provider.
- Betrag und Checknummer werden lokal strikt normalisiert; Präfixe wie `LE`
  oder `CHK` dürfen nicht ungeprüft in Domänenwerte gelangen.
- Ungültige Schreibweisen wie `20.-` bleiben sichtbare Vorschläge und werden
  nicht stillschweigend als sicherer Centbetrag übernommen.
- Ortsangaben bleiben wie alle KI-Werte korrigierbare Vorschläge. Im Test waren
  zwei konkrete Orte falsch und zwei wegen teilweiser Verdeckung leer.
- Für Rechnungsdaten im sichtbaren Format `TT.MM.JJ` verwendet der Prompt eine
  explizite, dokumentierte Jahrhundertregel. Der Emulator-Durchstich lieferte
  daraufhin vollständige, nicht mehr pauschal als mehrdeutig markierte Daten.
- Kein automatischer Fallback zu einem Cloudanbieter: Ein Wechsel zu Gemini
  erfordert eine ausdrückliche Nutzeraktion.

Dateinamen und extrahierte Inhalte bleiben ausschließlich im privaten
Testdaten-Repository.

## Privater Bildtest vom 04.12.2026: Qwen4 35B A3B

Dieselben 25 privaten Bilder wurden ausschließlich über `127.0.0.1` gegen das
neu installierte Qwen4 35B A3B (Q4_K_M, LM-Studio-Kennung `qwen4-35b-a3b`)
ausgewertet. Lauf A wiederholt Prompt und einfaches Schema vom 29.08.2026 und
ist direkt mit den damaligen Qwen3.8-Werten vergleichbar. Lauf B bildet die
Anfrage der App v0.5.0 nach: Prompt aus `GeminiPromptFactory`, striktes Schema
mit Kandidaten und Fundstellen aus `LocalAiExtractionProvider`. Sollwerte sind
die am 29.08.2026 am Original geprüften Ergebnisse; Beträge und Checknummern
wurden wie im Adapter normalisiert.

| Kennzahl | Qwen3.8 27B Q8, Format 29.08. | Qwen4, Format 29.08. | Qwen4, App-Format |
| --- | ---: | ---: | ---: |
| Formal gültige Ergebnisse | 25/25 | 25/25 | 25/25 |
| Median Einzelbeleg | 10,2 s | 3,5 s | 10,3 s |
| Zwischen- / Endrechnung | 33,5 / 27,2 s | 16,5 / 14,0 s | 16,5 / 12,8 s |
| Rechnungszeilen, Rechnungssummen | 26/26, 2/2 | 26/26, 2/2 | 26/26, 2/2 |
| Belege: Checknummer | 23/23 | 16/23 | 23/23 |
| Belege: Gesamtbetrag | 23/23 | 11/23 | 23/23 |
| Belege: Datum | 23/23 | 21/23 | 22/23 |
| Belege: Ort | 21/23 | 15/23 | 14/23 |
| Belege: Währung | 23/23 | 23/23 | 5/23 |

- Qwen4 ist mit dem Adapter technisch verträglich: Alle Antworten im App-Format
  waren gültig und vollständig, jeder Kandidat hatte eine Fundstelle. In der
  App genügt der Modellname `qwen4-35b-a3b`.
- Das einfache Schema vom August überfordert Qwen4 bei Einzelbelegen (leere
  Beträge und Checknummern, Präfixe, einmal Schemareste im Betrag). Mit Prompt
  und belegstellengebundenen Kandidaten des App-Formats traten diese Fehler
  nicht auf.
- Das App-Format erzeugt je Beleg im Median 864 statt rund 100 Ausgabe-Tokens.
  Der Geschwindigkeitsvorteil des Modells wird dadurch aufgezehrt.
- Qwen4 gab zwei Rechnungsbeträge mit Tausendertrennzeichen zurück
  (Muster `1,234.56`). `CurrencyAmount.parseMajorToMinor` lehnt zwei
  Trennzeichen bewusst ab, und der `StatementExtractionValidator` verwirft
  daraufhin die gesamte Rechnung. Bei Temperatur null ist das reproduzierbar;
  die betroffene Endrechnung ließe sich mit Qwen4 derzeit nicht übernehmen.
- Im App-Format blieb die Währung bei 18 von 23 Belegen leer, obwohl das
  gedruckte Kürzel `LE` sichtbar ist, und der Ort bei neun Belegen mit lesbarem
  Kopf. Falsche Orte oder Hotelnamen kamen im App-Format nicht mehr vor. Ein
  Datum der Schreibweise `TTMMM'JJ` wurde mit vertauschtem Tag und Jahr gelesen.
- Offen: Qwen3.8 wurde mit dem heutigen App-Format nicht erneut gemessen. Der
  Prompt vom August nannte die erwartete Währung noch ohne die spätere Regel,
  sie ohne sichtbaren Beleg leer zu lassen; damit lieferte auch Qwen4 23/23.
  Ob die leeren Währungen und Orte am Modell oder am Prompt liegen, zeigt erst
  der direkte Vergleich. Bis dahin bleibt Qwen3.8 die geprüfte Wahl.

Rohdaten, Bericht und die wiederholbaren Skripte liegen im privaten
Testdaten-Repository.

## Emulator-Durchstich vom 29.08.2026

Die Debug-App wurde ausschließlich auf `emulator-5554` aktualisiert; ein
verbundenes Telefon wurde nicht verwendet. Die Providerauswahl stand auf dem
privaten Qwen-Server und nutzte den öffentlichen HTTPS-Endpunkt:

- Ein echter Einzelbeleg übernahm Ort, Checknummer, Datum, Gesamtbetrag und
  Einzelposten sichtbar korrekt als ungespeicherten Editorvorschlag.
- Die private Endrechnung lieferte erneut 11 Zeilen; Zeilenzahl und deklarierte
  Gesamtsumme stimmten mit dem privaten Referenzlauf überein.
- Der anschließende lokale Abgleich ordnete den im Emulator vorhandenen
  passenden Beleg zu und erzeugte eine deutsche Qwen-Zusammenfassung.
- Ein zu positives erstes Kurzfazit und eine unbelegte Ursachenbehauptung
  führten zu verschärften Regeln: Bei offenen oder unsicheren Posten darf das
  Gesamturteil nicht „korrekt“ oder „vollständig“ lauten, und Ursachen dürfen
  nur aus verifizierten Warnungen oder Einträgen stammen. Der Wiederholungstest
  erfüllte diese Vorgabe.
