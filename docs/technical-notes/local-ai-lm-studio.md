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

## Privater Bildtest vom 04.12.2026: Qwen3.8 gegen Qwen4 35B A3B

Dieselben 25 privaten Bilder wurden ausschließlich über `127.0.0.1` gegen
Qwen3.8 27B Q8 und das neu installierte Qwen4 35B A3B (Q4_K_M,
LM-Studio-Kennung `qwen4-35b-a3b`) ausgewertet. Die Anfrage bildet App v0.5.0
nach: Prompt aus `GeminiPromptFactory`, striktes Schema mit Kandidaten und
Fundstellen aus `LocalAiExtractionProvider`, Temperatur null, Bilddaten
unverändert. Die Sollwerte wurden für alle Felder Bild für Bild am Original
abgelesen. Die Auswertung normalisiert wie der Adapter und bildet den
`StatementExtractionValidator` sowie die Zuordnungsregeln des
`ReconciliationMatcher` nach; eine abgelehnte Rechnung liefert dem Abgleich
keine Zeilen. Gemini wurde nicht gemessen.

### Bildausrichtung

19 der 25 Bilder sind quer gespeichert und tragen die Hochkant-Drehung nur als
EXIF-Orientierung, wie es Handykameras üblicherweise tun. Die App reicht
Bilddateien bis 18 MB unverändert an den Anbieter durch, und LM Studio wertet
die EXIF-Orientierung nicht aus: Das Modell sieht diese Bilder um 90° gedreht.
Eine direkte Frage nach der Schriftrichtung bestätigte das. Jeder Lauf wurde
deshalb mit Kopien wiederholt, in denen die Drehung in die Bildpunkte
eingerechnet ist („aufrecht“, volle Auflösung, JPEG-Qualität 94).

| Kennzahl | Qwen3.8, wie gesendet | Qwen4, wie gesendet | Qwen3.8, aufrecht | Qwen4, aufrecht |
| --- | ---: | ---: | ---: | ---: |
| Formal gültige Ergebnisse | 25/25 | 25/25 | 25/25 | 25/25 |
| Belege: Checknummer, Betrag, Währung und Datum richtig | 22/23 | 6/23 | 23/23 | 20/23 |
| Belege: alle Felder richtig | 18/23 | 5/23 | 20/23 | 16/23 |
| Belege: Währung | 22/23 | 6/23 | 23/23 | 20/23 |
| Belege: Postenmengen | 23/23 | 7/23 | 23/23 | 20/23 |
| Belege: Ort | 18/23 | 14/23 | 20/23 | 22/23 |
| Rechnungen von der App angenommen | 2/2 | 1/2 | 2/2 | 2/2 |
| Rechnungszeilen vollständig richtig | 15/26 | 24/26 | 26/26 | 26/26 |
| Belege automatisch zugeordnet (Abgleich nachgebildet) | 14/22 | 13/22 | 22/22 | 22/22 |
| Median Einzelbeleg | 22,7 s | 10,3 s | 22,3 s | 12,5 s |
| Zwischen- / Endrechnung | 28,1 / 22,4 s | 16,5 / 12,8 s | 28,1 / 21,9 s | 17,7 / 14,0 s |

Checknummer, Gesamtbetrag, Uhrzeit, Postenbeträge und Postennamen waren in
allen vier Läufen bei 23 von 23 Belegen richtig.

### Befunde

- Die Bildausrichtung wirkt stärker als die Modellwahl. Gedreht gesendet
  ordnet der Abgleich bei beiden Modellen nur 13 bis 14 von 22 Belegen
  automatisch zu, aufrecht bei beiden 22 von 22.
- Qwen3.8 liest gedrehte Einzelbelege fast vollständig. Bei einer gedreht
  gesendeten Rechnung standen aber alle Checknummern in der Beschreibung
  statt im Feld; die zugehörigen Belege findet der Abgleich dann nicht von
  selbst.
- Qwen4 lässt bei gedrehten Belegen Felder leer: die Währung bei allen 17 quer
  gespeicherten Belegen und bei keinem aufrecht gespeicherten, die Mengen bei
  16 von 17. Zwei Rechnungsbeträge kamen mit Tausendertrennzeichen (Muster
  `1,234.56`); `CurrencyAmount.parseMajorToMinor` lehnt zwei Trennzeichen
  bewusst ab, und der `StatementExtractionValidator` verwirft daraufhin die
  gesamte Rechnung.
- Aufrecht liegt Qwen4 knapp hinter Qwen3.8 und ist fast doppelt so schnell.
  Beide lesen alle Rechnungszeilen richtig, Tausendertrennzeichen traten nicht
  mehr auf. Bei den Einzelbelegen blieben mit Qwen4 je dreimal Währung und
  Menge und einmal der Ort leer; ein falscher Wert kam nicht vor. Qwen3.8
  lieferte einen falschen und zwei leere Orte.
- Wiederholbarkeit: Qwen3.8 lieferte für bytegleiche Bilder exakt dasselbe
  Ergebnis. Eine Wiederholung von Qwen4 nach dem Neuladen ergab dasselbe
  Gesamtbild; bei den gedreht gesendeten Bildern schwankten einzelne Felder
  (zwei Orte, ein Datum, die Mengen eines Belegs), bei den aufrecht
  gespeicherten nur die Rechtecke der Fundstellen.
- Qwen4 ist mit dem Adapter technisch verträglich: Alle Antworten waren gültig
  und vollständig, jeder Kandidat hatte eine Fundstelle. In der App genügt der
  Modellname `qwen4-35b-a3b`.
- Das App-Format erzeugt je Beleg rund 900 bis 1.100 Ausgabe-Tokens. Im
  einfachen Format vom 29.08.2026 (rund 100 Tokens) war Qwen4 mit einem Median
  von 3,5 Sekunden dreimal so schnell wie Qwen3.8, las Einzelbelege aber
  deutlich schlechter (Checknummer 16/23, Gesamtbetrag 11/23). Auch dieser Lauf
  verwendete die quer gespeicherten Dateien.

### Folgerungen

Umgesetzt nach v0.5.0:

- Die App rechnet die EXIF-Drehung vor dem Senden in die Bildpunkte ein
  (`AiImagePayloadReader`, gemeinsam für den lokalen Anbieter und Gemini;
  Einzelheiten in `decisions/ai-image-extraction.md`). Die Spalten „aufrecht“
  entsprechen damit dem, was die App künftig sendet. Ob Gemini die
  EXIF-Orientierung selbst auswertet, ist ungeprüft; die aufrechte Kopie
  schadet dort nicht.

Offen:

- Bis eine Version mit dieser Änderung veröffentlicht ist, bleibt Qwen3.8 die
  geprüfte Wahl. Mit aufrechten Bildern ist Qwen4 eine deutlich schnellere
  Alternative mit etwas mehr leeren Feldern, die in der App als prüfbedürftig
  erscheinen. Das gilt für Qwen4 ohne LM Studios Modellprofil; mit dem Profil
  blieben die Felder nicht mehr leer (siehe „Reasoning bei Qwen4“, zweiter
  Stand).
- Unabhängig vom Modell: eindeutige Tausendertrennzeichen tolerieren, damit
  eine einzelne so formatierte Zeile nicht die ganze Rechnung verwirft, und
  eine in der Beschreibung stehende Checknummer übernehmen, wenn das Feld leer
  ist. Mit aufrechten Bildern trat beides im Test nicht mehr auf.

Rohdaten, Bericht, Sollwerte und die wiederholbaren Skripte liegen im privaten
Testdaten-Repository.

## Reasoning bei Qwen4 und Qwen3.8 (05.12.2026)

Bis v0.5.0 sendet die App an den lokalen Endpunkt immer
`reasoning_effort: none`. Geprüft wurde, was Qwen4 mit Reasoning leistet – am
selben Tag zweimal, weil sich dazwischen die Einbindung des Modells in LM
Studio geändert hat. Maßgeblich ist der zweite Stand. Am Abend kam Qwen3.8
mit seinem Modellprofil dazu.

### Erster Stand, ohne Modellprofil: nur aus und an

In der Nacht war die GGUF-Datei ohne LM Studios Modellprofil eingebunden.

- Die Vorlage des Modells kennt nur `off`, `low`, `high` und `xhigh`; ohne
  Angabe gilt `high`. Eine Stufe „medium“ gibt es nicht.
- LM Studio nimmt über `/v1/chat/completions` die Werte `none`, `minimal`,
  `low`, `medium`, `high` und `xhigh` an, unterscheidet für dieses Modell aber
  nur aus (`none`) und an (alles andere, entspricht `high`): Bei Temperatur
  null lieferten alle Werte außer `none` exakt dieselbe Antwort. LM Studios
  eigene Schnittstelle nennt als unterstützte Einstellungen ausdrücklich nur
  `off` und `on`. `xhigh` ist auf diesem Weg derzeit nicht erreichbar.

Messung mit aufrechten Bildern:

| Kennzahl | Qwen3.8, ohne | Qwen4, ohne | Qwen4, mit Reasoning |
| --- | ---: | ---: | ---: |
| Belege: Checknummer, Betrag, Währung und Datum richtig | 23/23 | 21/23 | 23/23 |
| Belege: alle Felder richtig | 20/23 | 17/23 | 23/23 |
| Rechnungszeilen vollständig richtig | 26/26 | 26/26 | 26/26 |
| Belege automatisch zugeordnet (Abgleich nachgebildet) | 22/22 | 22/22 | 22/22 |
| Median Einzelbeleg | 22,3 s | 11,4 s | 34,9 s |
| Alle 25 Bilder | 9,6 min | 5,3 min | 17,8 min |
| Ausgabe-Tokens je Beleg (Median), davon Reasoning | 1.067, 0 | 966, 0 | 3.544, 2.592 |

- Mit Reasoning war Qwen4 der einzige Lauf ohne jede Abweichung bei den
  Einzelbelegen. Die ohne Reasoning leeren Währungen, Mengen und Orte waren
  gefüllt.
- Der Preis ist die dreifache Zeit je Beleg (25,7 bis 87,4 Sekunden); Qwen4
  ist dann langsamer als Qwen3.8 ohne Reasoning. Die Wartezeit der App von 240
  Sekunden reicht.
- Zehn der 23 Belege brauchten mehr als 4.000 Ausgabe-Tokens (Höchstwert
  9.300). Mit der heutigen Obergrenze der App bräche die Antwort dort ab; der
  Testlauf verwendete die vierfache Grenze. Die Rechnungen blieben mit rund
  2.200 und 2.600 Tokens weit unter ihrer Grenze.
- Je Variante ein Lauf. Ohne Reasoning schwankte Qwen4 zwischen zwei
  Ladevorgängen leicht (alle Felder richtig bei 16 und bei 17 von 23 Belegen).
  Qwen3.8 mit Reasoning wurde nicht gemessen.

### Zweiter Stand, mit dem offiziellen Modellprofil: vier Stufen

Seit dem Nachmittag ist dieselbe GGUF-Datei als `qwen/qwen4-35b-a3b` mit dem
offiziellen Modellprofil eingebunden und weiter unter der Kennung
`qwen4-35b-a3b` geladen.

- LM Studios eigene Modellliste `GET /api/v1/models` meldet für Qwen4
  `capabilities.reasoning.allowed_options` = `off`, `low`, `high`, `xhigh`,
  `on` und `default` = `high`, für Qwen3.8 zu diesem Zeitpunkt noch ohne
  Profil `off`, `on` und `default` = `on`. Die OpenAI-kompatible Liste
  `/v1/models` enthält diese Angaben nicht.
- `/v1/chat/completions` nimmt als `reasoning_effort` weiterhin `none`,
  `minimal`, `low`, `medium`, `high` und `xhigh` an und weist `off` und `on`
  mit HTTP 400 ab. Die Stufen wirken jetzt unterschiedlich: Eine Rechenfrage
  brauchte 0, 342, 529 und 941 Reasoning-Tokens bei `none`, `low`, `high` und
  `xhigh`. `medium` verhält sich wie `high`, `minimal` wie `low`.

Messung mit aufrechten Bildern, je Stufe ein Lauf direkt nacheinander, für
die Reasoning-Stufen mit 16.000 Ausgabe-Tokens je Beleg:

| Kennzahl | Qwen3.8, ohne | Qwen4 `none` | Qwen4 `low` | Qwen4 `high` | Qwen4 `xhigh` |
| --- | ---: | ---: | ---: | ---: | ---: |
| Belege: Checknummer, Betrag, Währung und Datum richtig | 23/23 | 23/23 | 23/23 | 23/23 | 22/23 |
| Belege: alle Felder richtig | 20/23 | 22/23 | 22/23 | 23/23 | 22/23 |
| Rechnungszeilen vollständig richtig | 26/26 | 26/26 | 26/26 | 26/26 | 26/26 |
| Belege automatisch zugeordnet (Abgleich nachgebildet) | 22/22 | 22/22 | 22/22 | 22/22 | 21/22 |
| Median Einzelbeleg | 22,3 s | 11,6 s | 47,9 s | 31,9 s | 70,8 s |
| Alle 25 Bilder | 9,6 min | 5,0 min | 18,1 min | 16,0 min | 31,2 min |
| Ausgabe-Tokens je Beleg (Median), davon Reasoning | 1.067, 0 | 1.056, 0 | 5.314, 4.332 | 3.518, 2.598 | 8.079, 6.917 |
| Ausgabe-Tokens je Beleg (Höchstwert) | – | 1.491 | 8.527 | 9.251 | 16.000 |

- Das Modellprofil hat mehr gebracht als das Reasoning: Ohne Reasoning liest
  Qwen4 jetzt 22 von 23 Belegen vollständig richtig statt 16 bis 17 und ist
  damit genauer als Qwen3.8 und doppelt so schnell.
- Die Stufen unterscheiden sich in der Trefferquote um höchstens einen Beleg,
  und das liegt innerhalb der Schwankung zwischen gleichen Läufen (nächster
  Abschnitt). `none` hatte einen falschen Ort, `low` ließ auf einem
  handgeschriebenen Beleg die Menge als mehrdeutig offen, `high` hatte keine
  Abweichung, `xhigh` einen abgeschnittenen Beleg.
- Berichtigt: Zunächst war auch `high` mit einer Abweichung gezählt. Das
  Modell hatte den handgeschriebenen Betrag buchstabengetreu als „20,-“
  geliefert, die Sollwerte ließen nur „20“ und „20.-“ gelten. Das war ein
  Fehler der Auswertung, kein Lesefehler.
- `low` war bei den Belegen langsamer als `high`, weil es mehr
  Reasoning-Tokens erzeugte; bei der Rechenfrage war es umgekehrt. Ob das
  stabil ist, zeigt ein einzelner Lauf nicht.
- `xhigh` braucht das Sechsfache der Zeit von `none` (53 bis 140 Sekunden je
  Beleg). Ein Beleg erreichte die 16.000 Ausgabe-Tokens noch im Reasoning und
  blieb ohne Ergebnis; zwei weitere lagen über 12.000. Ein Nachtest desselben
  Belegs mit 32.000 Ausgabe-Tokens endete nach 284 Sekunden ebenfalls noch im
  Reasoning (31.567 Tokens). Eine höhere Ausgabegrenze hilft dort also nicht;
  die App bleibt bei 16.000.
- `low` und `high` kommen mit 16.000 Tokens aus, die längste Antwort dauerte
  82 Sekunden.
- Das Messwerkzeug schickt die Stufe auch mit den Rechnungen mit, die App
  nicht. Alle 26 Zeilen waren bei jeder Stufe richtig; gebraucht wurden
  höchstens 4.654 Ausgabe-Tokens, weit unter den 12.000 der App. Einen Gewinn
  bringt Reasoning dort nicht, weil die Rechnungen schon ohne stimmen.

### Wie belastbar ein einzelner Lauf ist

Dass jeder der vier Läufe genau eine Abweichung zeigte, war Anlass für eine
Nachprüfung am selben Abend mit derselben geladenen Modellinstanz:

- Temperatur null wirkt: Dieselbe Textanfrage lieferte achtmal dieselbe
  Antwort, bei Temperatur eins sieben verschiedene.
- Dieselben zwei Belege unmittelbar nacheinander wiederholt (fünfmal `none`,
  je dreimal `low` und `high`): jedes Mal zeichengleiche Antworten, bei `low`
  und `high` auch zeichengleich mit dem Lauf vom Nachmittag.
- Alle 25 Bilder ohne Reasoning noch zweimal: 22, 21 und 22 von 23 Belegen
  vollständig richtig. Zeichengleich waren zwischen je zwei der drei Läufe
  nur 7, 13 und 19 der 25 Antworten. Meist weichen nur Fundstellen-Rechtecke
  und Kandidatenlisten ab; die bevorzugten Werte stimmten bei 23 bis 25 der 25
  Bilder überein.
- Die Antwort hängt also nicht von einer Zufallsauswahl ab, sondern davon,
  was der Server vorher verarbeitet hat. Die Ursache ist nicht geklärt;
  naheliegend ist sein Zwischenspeicher für bereits verarbeitete Eingaben, der
  die Berechnung in andere Teilschritte zerlegt. Kleine Rundungsunterschiede
  kippen die Antwort dort, wo das Modell unentschieden ist.
- Folge für die Messung: Ein Unterschied von einem Beleg zwischen zwei Läufen
  sagt nichts. Belastbar ist nur, was sich wiederholt.
- Wiederholt hat sich: Auf einem Beleg nennt Qwen4 ohne Reasoning in allen
  acht Antworten den Hotelnamen statt des Bewirtungsorts, mit Reasoning in
  allen zehn den richtigen Ort. Auch der bei `xhigh` abgeschnittene Beleg
  wiederholte sich im Nachtest.
- Der handgeschriebene Beleg (Menge als Wort und als Zahl, Betrag als „20,-“)
  ist der einzige, dessen Schreibweise je nach Stufe wechselt.

### Qwen3.8 mit seinem Modellprofil: drei Stufen

Seit dem Abend ist auch Qwen3.8 (dieselbe Q8-Datei) mit dem offiziellen
Modellprofil eingebunden, als `qwen/qwen3.8-27b`.

- `GET /api/v1/models` meldet `off`, `low`, `medium`, `xhigh`, `on` und
  `default` = `xhigh`. Die App zeigt daraus `off`, `low`, `medium`, `xhigh`.
- `/v1/chat/completions` weist `off` und `on` auch für dieses Modell ab;
  `none` schaltet das Reasoning aus. `minimal` verhält sich wie `low`, `high`
  wie `xhigh`. Die Rechenfrage brauchte 0, 484, 399 und 632 Reasoning-Tokens
  bei `none`, `low`, `medium` und `xhigh`.
- Der Test `LocalAiReasoningIntegrationTest` hat den gezeichneten Beleg mit
  allen vier angezeigten Einstellungen richtig gelesen.

Messung wie bei Qwen4 (aufrechte Bilder, je Stufe ein Lauf, 16.000
Ausgabe-Tokens für die Reasoning-Stufen); Qwen4 war währenddessen entladen:

| Kennzahl | Qwen3.8 `none` | Qwen3.8 `low` | Qwen3.8 `medium` | Qwen3.8 `xhigh` |
| --- | ---: | ---: | ---: | ---: |
| Belege: Checknummer, Betrag, Währung und Datum richtig | 23/23 | 23/23 | 23/23 | 23/23 |
| Belege: alle Felder richtig | 20/23 | 21/23 | 20/23 | 21/23 |
| Rechnungszeilen vollständig richtig | 26/26 | 26/26 | 26/26 | 26/26 |
| Belege automatisch zugeordnet (Abgleich nachgebildet) | 22/22 | 22/22 | 22/22 | 22/22 |
| Median Einzelbeleg | 21,4 s | 46,4 s | 42,9 s | 72,7 s |
| Alle 25 Bilder | 9,2 min | 19,9 min | 18,2 min | 34,3 min |
| Ausgabe-Tokens je Beleg (Median), davon Reasoning | 1.055, 0 | 2.444, 1.287 | 2.176, 1.139 | 3.533, 2.512 |
| Ausgabe-Tokens je Beleg (Höchstwert) | 1.463 | 3.459 | 2.853 | 10.988 |

- Qwen3.8 bleibt bei jeder Stufe hinter Qwen4 (20 bis 21 gegen 22 bis 23 von
  23 Belegen). Der Abstand ist größer als die Schwankung zwischen gleichen
  Läufen und hat eine wiederkehrende Ursache.
- Alle Abweichungen betreffen den Ort, fast alle dieselben drei Belege, auf
  denen der Hotelname auffälliger gedruckt ist als der Bewirtungsort. Qwen3.8
  nennt dort auf einem Beleg bei jeder Stufe den Hotelnamen, auf einem den
  Hotelnamen oder nichts und auf einem nur ohne Reasoning. Qwen4 liest zwei
  der drei bei jeder Stufe richtig und den dritten mit Reasoning.
- Reasoning hilft Qwen3.8 damit bei genau einem Beleg. Bei `medium` kam ein
  verstümmelter Ort auf einem Beleg mit verdecktem Anfang dazu.
- Das Modellprofil hat bei Qwen3.8 ohne Reasoning nichts verändert (20 von 23
  wie am 04.12.2026); bei Qwen4 hatte es die Trefferquote deutlich gehoben.
- Qwen3.8 denkt kürzer nach als Qwen4 (ein Drittel bis halb so viele
  Reasoning-Tokens), erzeugt aber nur rund 51 statt 110 Tokens je Sekunde.
  Mit Reasoning sind beide deshalb etwa gleich schnell, ohne ist Qwen4 doppelt
  so schnell.
- `low` und `medium` unterscheiden sich kaum. `xhigh` wurde nie abgeschnitten,
  brauchte für einen Beleg aber 233 Sekunden und lag damit knapp unter den 240
  Sekunden, die die App wartet.
- Rechnungen: alle 26 Zeilen bei jeder Stufe richtig, höchstens 2.732
  Ausgabe-Tokens (das Messwerkzeug schickt die Stufe mit, die App nicht).
- Je Stufe ein Lauf, ohne Wiederholung.

### Umsetzung in der App

In den Einstellungen des eigenen KI-Servers steht „Reasoning bei
Einzelbelegen“ mit den Stufen, die der Server für das eingetragene Modell
meldet; die Regeln stehen in `decisions/ai-image-extraction.md`. Gesendet wird
weiter über `/v1/chat/completions`. Ohne gespeicherte Stufe bleibt es bei
`none` und 4.000 Ausgabe-Tokens.

Nicht geprüft:

- die Abfrage aus der App über den öffentlichen HTTPS-Zugang mit Anmeldung
  (ohne Anmeldung antwortet der Zugang für `/api/v1/models` wie für
  `/v1/models` mit HTTP 401),
- ein Modell, das Stufen ohne `off` meldet,
- Reasoning bei Rechnungen in der App, bei reiner Texterkennung und bei
  Abgleichszusammenfassungen; alle drei senden weiter `none`.

## Ort: Hotelname oder Bewirtungsort (05./06.12.2026)

Nach den Reasoning-Messungen betrafen fast alle verbliebenen Abweichungen
beider Modelle den Ort: Hotelname statt Bewirtungsort. Betroffen sind Belege,
deren Kopf drei Namenszeilen trägt – Hotel, Stadt, Bewirtungsort – und bei
denen der Hotelname selbst nach einem Lokal klingt („… Beach Club“), der
Bewirtungsort dagegen nach einer Ortsangabe („… Beach“).

### Das Modell gefragt

Beide Modelle bekamen ihren Fehlbeleg mit der Anfrage der App, danach ihre
eigene Antwort, den richtigen Wert und die Bitte, den Fehler zu begründen und
die Anweisung für den Ort neu zu formulieren – einmal ohne, einmal mit
Reasoning (privates Werkzeug `tools/confront-model.mjs`).

- Ohne Reasoning räumten beide ein, dass der Hotelname ausgeschlossen ist,
  behaupteten aber, der Beleg nenne gar keinen eigenen Bewirtungsort. Mit
  Reasoning nannten beide sofort den richtigen.
- Begründet haben beide gleich: die erste, auffälligste Kopfzeile genommen,
  deren Name „Beach“ und „Club“ enthält, und den eigentlichen Ort für eine
  Adresszeile gehalten.
- Solche Erklärungen sind nachträglich geschriebene Texte, keine Auskunft
  darüber, wie die Antwort entstand. Die Vorschläge wurden deshalb gemessen.

### Gemessen

Jede Fassung ersetzt nur den Absatz zum Ort. Sieb: die acht Belege mit
besonderem Kopf (die drei oben beschriebenen, drei mit teilweise verdecktem
Kopf, ein handgeschriebener, ein einzelner eines weiteren Bewirtungsorts),
ohne Reasoning. Mehrere Zahlen in einer Zelle sind mehrere Läufe.

| Fassung des Absatzes zum Ort | Qwen4 | Qwen3.8 |
| --- | ---: | ---: |
| Anweisung bis v0.5.0 (Beispiel nennt das Hotel der Testbelege) | 7/8, 7/8 | 5/8 |
| dieselbe, Beispiel mit erfundenem Hotel | 4/8 | 5/8 |
| dieselbe ohne Beispiel | 3/8 | – |
| erfundenes Beispiel, Hotelname der Reise ausdrücklich genannt | 5/8 | – |
| Vorschlag von Qwen4 ohne Reasoning | 2/8 | – |
| Vorschlag von Qwen4 mit Reasoning | 4/8 | – |
| eigene Fassung: Kopf vom Allgemeinen zum Besonderen, letzte Namenszeile | 7/8 | 8/8 |
| wie zuvor, Kopfzeilen in einem zusätzlichen Feld zuerst abschreiben | 8/8 | 7/8 |
| Vorschlag von Qwen3.8 mit Reasoning | 8/8 | 8/8 |
| wie zuvor mit dem vom Modell vorgeschlagenen Satz am Anfang | 7/8 | 7/8 |
| Anweisung bis v0.5.0, davor „I am not a human. I only want facts.“ | 8/8, 8/8, 8/8 | 6/8 |
| Anweisung bis v0.5.0, davor ein belangloser Satz (Gegenprobe) | 7/8 | – |

Alle 25 Bilder, ohne Reasoning, Belege mit allen Feldern richtig:

| Fassung des Absatzes zum Ort | Qwen4 | Qwen3.8 |
| --- | ---: | ---: |
| Anweisung bis v0.5.0 | 22/23 (in drei Läufen 22, 21, 22) | 20/23 |
| Vorschlag von Qwen3.8 mit Reasoning – jetzt in der App | 23/23, 23/23 | 23/23 |
| eigene Fassung, letzte Namenszeile | 22/23, 22/23 | 23/23 |
| wie zuvor, Kopfzeilen zuerst abschreiben | 23/23, 23/23 | 22/23 |
| eigene Fassung, davor „I am not a human. I only want facts.“ | 23/23 | 23/23 |

Checknummer, Betrag, Währung und Datum, die Rechnungszeilen (26/26) und die
automatische Zuordnung (22/22) sind bei jeder Fassung vollständig. Zeit je
Beleg und Ausgabe-Tokens ändern sich nicht; die neue Anweisung ist rund 120
Eingabe-Tokens länger.

### Befunde

- Das Beispiel der alten Anweisung war eine Krücke: Es nannte das Hotel der
  Testbelege. Mit einem erfundenen Hotel im Beispiel fällt Qwen4 im Sieb von 7
  auf 4 von 8 und nennt den Hotelnamen auch auf Belegen, die es vorher richtig
  las. Die guten Zahlen von Qwen4 beruhten also zum Teil darauf, dass die
  Anweisung dieses eine Hotel kannte; bei einem anderen Hotel hätte die App
  schlechter gelesen, als die Messungen zeigten. Qwen3.8 hat das Beispiel nicht
  genutzt.
- Den Hotelnamen ausdrücklich zu nennen hilft nicht: Qwen4 weicht dann auf die
  Stadt aus oder lässt den Ort leer. Es fehlt nicht das Wissen, welche Zeile
  das Hotel ist, sondern dass die unscheinbare dritte Zeile ein Bewirtungsort
  ist.
- Die Vorschläge von Qwen4 sind schlechter als die alte Anweisung. Der
  Vorschlag von Qwen3.8 mit Reasoning löst es bei beiden Modellen. Er
  beschreibt den Hotelnamen als Marke des Hauses, die Wörter wie „Beach“ oder
  „Club“ enthalten darf, und den Ort als Bereich darunter.
- Ein Satz am Anfang der Anweisung, den dasselbe Modell zusätzlich vorschlug,
  verschlechtert es wieder (Stadt statt Ort). Mehr Nachdruck ist nicht besser.
- Die eigene Fassung mit der „letzten Namenszeile“ löst das Hotel-Problem
  ebenfalls; Qwen4 kürzt damit auf einem Beleg mit halb verdeckter Zeile den
  Ort wiederholt um das angeschnittene Wort.
- Die Kopfzeilen zuerst abschreiben zu lassen hilft Qwen4 und schadet Qwen3.8,
  das dann auf dem handgeschriebenen Beleg die letzte abgeschriebene Zeile
  nimmt. Es wäre zudem eine Änderung am Antwortformat.
- „I am not a human. I only want facts.“ vor der Anweisung wirkt messbar und
  wiederholbar auf einen der Belege (bei Qwen4 in vier von vier Läufen, mit
  einem belanglosen Satz an derselben Stelle nicht). Ohne das Hotel im
  Beispiel bewirkt der Satz nichts. Warum er wirkt, ist nicht geklärt; in der
  App steht er nicht, weil die gewählte Fassung ohne ihn vollständig liest.

### Umsetzung in der App

- `GeminiPromptFactory`: Absatz zum Ort durch den Vorschlag von Qwen3.8
  ersetzt, zeichengleich mit der gemessenen Anfrage. Die Anweisung nennt kein
  echtes Hotel mehr.
- `normalizeLocalLocation`: Sternchen am Anfang und Ende des Ortes und seiner
  Vorschläge entfernt die App selbst. Ist der Anfang einer Kopfzeile verdeckt,
  lieferten die Modelle sonst „…Rest.**“.

### Grenzen

- Alle Testbilder stammen aus einem Hotel, 22 der 23 Belege aus demselben
  Kassensystem mit demselben Kopf. Die Anweisung nennt dieses Hotel nicht
  mehr, die Zahlen zeigen also die Regel – aber nur an diesem einen Kopf. Mit
  Belegen anderer Hotels ist sie nicht gemessen.
- Gemini bekommt dieselbe Anweisung und ist nicht gemessen.
- Mit Reasoning wurde die neue Anweisung nicht gemessen.

## Modellliste und Modellauswahl (06.12.2026)

Die Einstellungen zum eigenen Server bieten die Modelle des Servers zur
Auswahl an. Reihenfolge der Angaben: Serveradresse, Authentifizierung,
Verbindungstest, danach Modell und Reasoning-Stufe.

### Was der Server meldet

Stand des eigenen LM-Studio-Servers mit geladenem Qwen4 (Kennung der
geladenen Instanz `qwen4-35b-a3b`):

- `GET /v1/models` nennt vier Kennungen: `qwen4-35b-a3b` (die geladene
  Instanz), `qwen/qwen3.8-27b`, `qwen/qwen4-35b-a3b` (die Schlüssel der beiden
  Sprachmodelle) und `text-embedding-nomic-embed-text-v1.5`. Dasselbe Modell
  steht also zweimal da, und das Embedding-Modell ist nicht als solches
  erkennbar.
- `GET /api/v1/models` nennt drei Einträge mit `type` (`llm` oder
  `embedding`), `key`, `display_name`, `quantization.name`,
  `loaded_instances[].id`, `capabilities.vision` und `variants`.

### Regel der App (`localAiModelChoices`)

- Angeboten wird nur, was `GET /v1/models` nennt. Ist Just-in-Time-Laden am
  Server aus, nennt diese Liste nur geladene Modelle; ein Modell, das dort
  fehlt, nähme der Chat-Endpunkt nicht an.
- Die native Liste ergänzt: ein Eintrag je Modell, Anzeigename, Quantisierung,
  „geladen“ oder „nicht geladen“, „liest keine Bilder“. Einträge, deren `type`
  nicht `llm` ist, entfallen. Geladene Modelle stehen oben.
- Ein geladenes Modell wird unter der Kennung seiner geladenen Instanz
  angeboten, ein nicht geladenes unter seinem Schlüssel (oder einer Variante,
  wenn nur die gelistet ist). Hat ein Modell mehrere geladene Instanzen,
  erscheint jede.
- Kennungen, die die native Liste nicht kennt, bleiben ohne Zusatzangaben
  wählbar. Antwortet die native Liste nicht (anderer Server, vom Proxy
  gesperrt), erscheinen alle Kennungen unverändert.
- Nichts wird aus dem Modellnamen abgeleitet.

Warum die Kennung der Instanz: Ob LM Studio eine Anfrage mit dem Schlüssel
`qwen/qwen4-35b-a3b` der unter anderem Namen geladenen Instanz zuordnet oder
eine zweite Kopie lädt, ist nicht geprüft. Der Versuch hätte auf dem Server
ein zweites 37-GB-Modell laden können und unterblieb deshalb. Mit der Kennung
der Instanz stellt sich die Frage nicht.

### Geprüft

- Unit-Tests: `LocalAiModelsTest` (Zuordnung, mit der Antwortform des eigenen
  Servers), `LocalAiConnectionTesterTest` (Test ohne Modell, native Liste über
  dieselbe Adresse mit Proxy-Präfix und Anmeldung, abgelehnte native Liste).
- Gegen den echten Server, nur lesend: `LocalAiModelsIntegrationTest`
  (`BILLCHECK_TEST_LM_STUDIO=1`). Aus den vier Kennungen werden zwei Einträge:
  „Qwen4 35B A3B“ als `qwen4-35b-a3b`, geladen, liest Bilder; „Qwen3.8 27B“
  als `qwen/qwen3.8-27b`, nicht geladen.
- Darstellung und Auswahl: `LocalAiModelChoiceListUiTest` auf dem Emulator
  `BillCheck_Test_API_36`. Der Test legt ein Bild der Liste ab, wenn der Build
  `additionalTestOutputDir` übergibt
  (`app/build/outputs/connected_android_test_additional_output/`).
- Die neue Reihenfolge wurde im Emulator am geöffneten Einstellungsdialog
  angesehen, ohne Server.

### Nicht geprüft

- Die Auswahl im laufenden Dialog gegen einen Server: Die App verlangt HTTPS,
  der Emulator erreicht den Server nur unverschlüsselt, und der HTTPS-Zugang
  braucht die Anmeldung des Nutzers.
- Ob der HTTPS-Zugang `GET /api/v1/models` durchlässt. Wenn nicht, erscheinen
  die vier Kennungen ohne Zusatzangaben.
- Die Wahl eines nicht geladenen Modells. Sie wurde nicht ausgelöst, weil der
  Server dabei ein Modell laden würde.

### Stolpersteine beim Emulatortest

- Hängt ein Handy am PC, installiert `connectedDebugAndroidTest` auf jedem
  verbundenen Gerät. `ANDROID_SERIAL=emulator-<Port>` beschränkt den Lauf auf
  den Emulator.
- Der Emulator hat rund 550 MB frei, die Debug-APK ist 111 MB groß. Eine
  liegen gebliebene `/data/local/tmp/app-debug.apk` ließ `installDebug` mit
  `INSTALL_FAILED_INSUFFICIENT_STORAGE` scheitern; nach dem Löschen ging es.
- In Git Bash wird aus `/sdcard/…` in adb-Befehlen ein Windows-Pfad;
  `MSYS_NO_PATHCONV=1` verhindert das.

## Muse Glimmer 1.5 gegen Qwen4 (22.12.2026)

Gemessen mit den 25 privaten Testbildern (23 Belege, 2 Rechnungen), aufrecht
und mit der Anfrage der App. Muse Glimmer 1.5 30B in Metas INT4-Fassung
(17,4 GB mit Bildteil), Qwen4 35B A3B in Q4_K_M (37 GB). Beide mit
`--gpu max`, Kontext 65.536 und einem parallelen Platz.

| Kennzahl | Qwen4 none | Qwen4 low | Muse low (zwei Läufe) | Muse none |
| --- | ---: | ---: | ---: | ---: |
| Belege: alle Felder richtig | 23/23 | 23/23 | 23/23, 23/23 | 3/23 |
| Rechnungszeilen vollständig richtig | 26/26 | 26/26 | 26/26, 26/26 | 26/26 |
| Belege automatisch zugeordnet | 22/22 | 22/22 | 22/22, 22/22 | 3/22 |
| Median je Einzelbeleg | 11,7 s | 33,4 s | 24,3 s | 87,9 s |
| Ausgabe-Tokens je Beleg (Median) | 1.055 | 3.604 | 1.030 | 3.944 |

### Befunde

- Muse liest mit `low` alles fehlerfrei, braucht aber gut doppelt so lange wie
  Qwen4 ohne Reasoning. Qwen4 bleibt für die App die bessere Wahl.
- Muse hat keine Stufe „aus“. Der Server meldet `low`, `medium`, `high` und
  `xhigh`. `reasoning_effort: none` nimmt er an, das Modell denkt trotzdem etwa
  so lange wie bei `xhigh`. 20 von 23 Belegen liefen dadurch ins Limit von
  4.000 Ausgabe-Tokens und lieferten kein Ergebnis.
- Kennt die App die Stufen, wählt sie die niedrigste vor, hier `low`, und
  speichert sie mit den Einstellungen. Kennt sie die Stufen nicht (native Liste
  gesperrt), sendet sie `none`, und Belege scheitern mit Muse meist.
- Rechnungen, Zeilentranskript und Zusammenfassung sendet die App immer mit
  `none`. Die beiden Rechnungen gelangen mit Muse, dauerten aber 58 und 81 s.
  Transkript und Zusammenfassung sind mit Muse nicht geprüft; ihre Limits
  (4.000 und 1.000) sind knapper als das der Rechnungen (12.000).

### Rechenmodul von LM Studio

- Muse braucht ein neueres Modul als 2.86.0 (llama.cpp, CUDA 12). Dort bricht
  das Laden mit „unknown projector type: muse-glimmer-1.5“ ab; mit 2.89.0 geht
  es.
- Mit 2.89.0 liest Qwen4 etwas schneller (10,2 s), lässt aber auf einem Beleg
  den Ort leer: 22/23. Einzeln wiederholt blieb er mit 2.89.0 fünfmal leer und
  war mit 2.86.0 viermal richtig. Ein Modulwechsel kann das Leseergebnis also
  ändern, ohne dass Modell oder Anweisung sich ändern; danach neu messen.
- Auf dem eigenen Server ist wieder 2.86.0 ausgewählt, 2.89.0 liegt daneben.

### Nicht geprüft

Muse in der App auf einem Gerät, mit Metas Beschleuniger (`dflash`), mit
höheren Stufen und in 8 Bit.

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
