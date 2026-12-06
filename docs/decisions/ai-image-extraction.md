# KI-gestützte Bildauswertung

Status: verbindlich

## Entscheidung

Jede KI-Auswertung hängt hinter der domäneneigenen Schnittstelle
`AiExtractionProvider`. Implementiert sind Gemini und ein privater,
OpenAI-kompatibler Server. Beleg- und Rechnungsdaten bleiben
providerunabhängige Kotlin-Typen; ein Anbieterwechsel verändert deshalb weder
Room noch die Editoren.

Ein eigener, OpenAI-kompatibler Server kann unabhängig davon in den
Einstellungen vorbereitet und über `GET /v1/models` geprüft werden. URL,
Modell, Authentifizierungsart und Benutzername liegen in privaten
App-Einstellungen; Kennwort oder Bearer-Token werden wie Cloud-API-Schlüssel
mit dem Android Keystore verschlüsselt. Der Verbindungstest sendet keine
Belegbilder. Der Nutzer wählt ausdrücklich zwischen dem privaten Server und
Gemini; ein automatischer Cloud-Fallback findet nicht statt.

Das Modell des eigenen Servers wird aus dessen Liste gewählt. Die
Einstellungen folgen der Reihenfolge, in der die Angaben gebraucht werden:
Serveradresse, Authentifizierung, Verbindungstest, danach Modell und
Reasoning-Stufe. Der Verbindungstest braucht noch kein Modell; seine Antwort
ist die Auswahlliste. Maßgeblich ist, was `GET /v1/models` nennt, denn nur
diese Kennungen nimmt der Chat-Endpunkt an. LM Studios `GET /api/v1/models`
ergänzt, soweit erreichbar: ein Eintrag je Modell statt je Kennung,
Anzeigename, Quantisierung, ob das Modell geladen ist und ob es Bilder liest;
Modelle anderer Art wie Embedding-Modelle entfallen. Ein geladenes Modell wird
unter der Kennung seiner geladenen Instanz angeboten, ein nicht geladenes
unter seinem Schlüssel. Nichts davon wird aus dem Modellnamen abgeleitet;
fehlt die native Liste, erscheinen die Kennungen unverändert. Die Kennung
bleibt von Hand eintragbar. Die App lädt und entlädt keine Modelle; bei einem
nicht geladenen Modell weist sie darauf hin, dass der Server es je nach
seiner Einstellung erst beim ersten Auftrag lädt.

Für Einzelbelege kann beim eigenen Server eine Reasoning-Stufe gewählt werden.
Die App leitet die Stufen nie aus dem Modellnamen ab, sondern fragt sie bei LM
Studio ab: `GET /api/v1/models` mit derselben Authentifizierung, beim
Verbindungstest, nach einer Änderung von Modell oder Serveradresse und beim
Öffnen der Einstellungen, solange zu dem Modell noch nichts bekannt ist. Das
Modell wird über die Kennung einer geladenen Instanz, über `key` oder über
einen Variantennamen gefunden. Angezeigt werden die gemeldeten
`capabilities.reasoning.allowed_options` unübersetzt und von niedrig nach
hoch, soweit `POST /v1/chat/completions` sie als `reasoning_effort` ausdrücken
kann: `off` wird als `none` gesendet; `on` wird nur angeboten, wenn das Modell
keine einzelnen Stufen meldet, und als `high` gesendet. Vorbelegt ist die
niedrigste Stufe, nie der Modellstandard. Die Auswahl wird je Server und
Modell gespeichert; solange für ein Modell nichts gespeichert ist, sendet die
App wie zuvor `none`. Meldet der Server nichts oder ist er nicht erreichbar,
zeigt die App „Reasoning-Stufen nicht ermittelbar“ und behält die gespeicherte
Stufe bei. Reasoning-Tokens zählen zur Ausgabegrenze, deshalb gelten für
Einzelbelege 4.000 Ausgabe-Tokens ohne und 16.000 mit Reasoning. Werden
Antworten abgeschnitten, ist zuerst diese Ausgabegrenze zu prüfen, nicht das
Kontextfenster des Servers. Rechnungen, reine Texterkennung und
Abgleichszusammenfassungen senden weiterhin `none`.

Der ausgewählte Anbieter erhält das Bild ausschließlich nach der ausdrücklichen
Aktion „Bild auswerten“. In einem neuen, seit dem Öffnen unveränderten Beleg
werden die besten Treffer direkt in den Editor übernommen. Bei bestehenden
oder zwischenzeitlich bearbeiteten Belegen bleibt das Ergebnis zunächst als
oranger, feldnaher Vorschlag sichtbar und wird über einen direkt unter den
Bildaktionen liegenden Review-Bereich angenommen oder verworfen. Dieser
Bereich darf nur nach einer im gerade geöffneten Editor gestarteten Auswertung
erscheinen; ein älteres Provider-Ergebnis löst ihn nicht erneut aus. Das
Ergebnis wird niemals unmittelbar in Room gespeichert.

Belegantworten trennen gedruckte Mengen von Artikelbezeichnungen und liefern
für fachliche Felder bis zu drei bildgestützte Kandidaten mit Evidenz,
Sicherheit und grober Position. Vorschlagsmenüs liegen außerhalb des
editierbaren Textfeldes, damit Cursor und Textmarkierung bis zum letzten Zeichen
frei bleiben. Während einer laufenden Analyse geänderte Nutzerwerte werden bei
der Antwort und bei einer späteren Sammelübernahme nicht überschrieben.
Manuell gewählte Alternativkandidaten gelten für das jeweilige Feld als
entschieden. Strukturelle Änderungen an einer Postenliste erfordern eine
eigene ausdrückliche Entscheidung; ein unbemerkter Listentausch findet nicht
statt. Aktuelle Posten ohne positionsgleichen KI-Posten werden orange als bei
der Listenübernahme entfallend gekennzeichnet.

Datum und Uhrzeit sind getrennte KI-Felder. Die Uhrzeit wird nur aus einer
sichtbar gedruckten Angabe übernommen, als `HH:mm` normalisiert und niemals aus
Foto-Metadaten, aktueller Gerätezeit oder Öffnungszeiten abgeleitet. Im Editor
bleibt sie separat änderbar und wird gemeinsam mit dem Datum im vorhandenen
Belegzeitstempel gespeichert; deshalb ist keine zusätzliche Room-Spalte nötig.

Kopfwerte und Posten sind zwei gleichzeitige, voneinander unabhängige
Übernahmeaktionen. Sie dürfen in beliebiger Reihenfolge ausgeführt oder durch
Abbrechen beziehungsweise Speichern beide ignoriert werden; eigene
„Behalten“-Schaltflächen sind deshalb nicht nötig.

Die erwartete Währung ist nur Kontext und niemals Ersatz für sichtbare
Währungsevidenz. Das Modell liefert bei fehlender oder uneindeutiger Evidenz
einen leeren Code. Der Editor zeigt eine erkannte Währung auch dann orange an,
wenn sie der aktuellen Auswahl entspricht, und benennt ein leeres oder nicht
nutzbares Ergebnis ausdrücklich.

Der fachliche Extraktionslauf enthält bewusst kein Volltranskript. Erst die
separate Nutzeraktion „Text im Bild auswählen“ fordert ein räumliches
KI-Transkript an und fusioniert es mit der lokalen ML-Kit-Zeichengeometrie.
Diese Trennung verkürzt und stabilisiert die normale Belegauswertung. Die
Hybridlage unterstützt die manuelle Auswahl direkt im Bild, ist aber keine
automatische Wahrheit: KI-Positionen und proportional ergänzte Zeichen bleiben
Näherungen.

Eine lokale Plausibilitätsprüfung ersetzt niemals die gedruckte Gesamtsumme
durch die Summe erkannter Posten, weil Steuern, Service, Rabatt oder
unvollständig erkannte Zeilen legitime Abweichungen verursachen. Entspricht die
vorgeschlagene Gesamtsumme jedoch auffällig genau einem von mindestens zwei
Posten, wird nur dieser Betrag von der automatischen Übernahme ausgenommen und
im Editor ausdrücklich zur Prüfung markiert.

Die Stapelverarbeitung verwendet denselben providerunabhängigen
Extraktionsvertrag, speichert ihre Ergebnisse aber ohne vorgeschalteten Editor
direkt als Belege. Provideraufrufe werden appweit serialisiert; insbesondere
laufen Stapel, Einzelbeleg, Rechnungsanalyse und räumliches Transkript nicht
gleichzeitig gegen einen lokalen Qwen-Server. Eine persistente Room-
Warteschlange sichert Reihenfolge, Einzelwiederholung und Wiederaufnahme beim
nächsten App-Start. Die Warteschlangen-ID ist zugleich die ID des erzeugten
Belegs, sodass ein Absturz zwischen Beleg- und Statusspeicherung keinen
doppelten Datensatz erzeugt.

Automatische Übernahme bedeutet im Stapel nicht ungeprüfte Gewissheit. Fehlende
Pflichtangaben, ungültige Zeitangaben, Kandidatenkonflikte, eine auffällige
Gesamtsumme, unvollständige Posten, eine mögliche Dublette sowie eine fehlende
oder in der Reise nicht eingerichtete Währung werden als Review-Gründe am
Beleg gespeichert. Solche Belege bleiben vollständig editierbar und werden in
der Belegliste orange markiert. Eine manuelle Speicherung bestätigt den
geprüften Zustand.

Auch sprachliche Abgleichsfazits erhalten ausschließlich lokal vorbereitete
Fakten. Belegdaten werden deterministisch als anzeigefertiges Kalenderdatum der
Ausgabesprache formatiert; Unix-Zeitstempel werden dem Sprachmodell weder zur
Umrechnung noch zur Darstellung überlassen. Das Modell darf ein solches Datum
nur sprachlich einbetten, nicht neu berechnen oder umformatieren.

API-Schlüssel liegen verschlüsselt mit einem nicht exportierbaren AES/GCM-
Schlüssel im Android Keystore. Klartextschlüssel gehören weder in Ressourcen,
BuildConfig, Logs, Backups noch in Git.

Die Auswertung sendet das Originalbild, solange es unter der Inline-Grenze
liegt und seine Bildpunkte bereits aufrecht stehen. Handykameras speichern ein
Hochkantfoto meist quer und vermerken die Drehung nur als EXIF-Orientierung;
der lokale Endpunkt wertet sie nicht aus, das Modell läse den Beleg dann um 90°
gedreht. Ein solches Bild wird deshalb vor dem Senden aufrecht neu kodiert
(`AiImagePayloadReader`, für Gemini und den lokalen Anbieter gemeinsam). Beim
Neukodieren – wegen der Drehung oder weil die Datei übergroß ist – gilt
JPEG-Qualität 94 und eine längste Kante von höchstens 4.096 Pixeln, sodass ein
übliches 12-Megapixel-Foto seine volle Auflösung behält. Bis v0.5.0 wurden nur
übergroße Dateien neu kodiert, auf höchstens 3.072 Pixel. Das gespeicherte
Belegbild und das Galerieoriginal bleiben unverändert. Strukturierte
JSON-Ausgabe begrenzt das Ergebnis auf die erwarteten Beleg- oder
Rechnungsfelder.

## Fachliche Extraktionsregeln

- `location` enthält nur den konkreten Bewirtungsort, beispielsweise
  „Sunset Lobby“ oder „Beach Restaurant“ – niemals Hotel-/Resortname, Stadt,
  Land oder Adresse. Die Anweisung beschreibt, woran der Hotelname im Belegkopf
  zu erkennen ist (meist die erste Zeile, auch wenn er Wörter wie „Beach“ oder
  „Club“ enthält) und dass eine darunter genannte Bar, ein Pool oder ein
  Strand der Ort ist.
- Die Anweisung nennt kein echtes Hotel und keinen echten Bewirtungsort, auch
  nicht als Beispiel. Bis v0.5.0 stand dort das Hotel der Testbelege; damit
  kannte das Modell diesen einen Namen statt der Regel, und Messungen mit
  diesen Belegen fielen besser aus, als die Anweisung war
  (`GeminiPromptFactoryTest` prüft das).
- Sternchen, mit denen Kassen Kopfzeilen einrahmen, entfernt die App selbst am
  Anfang und Ende des Ortes und seiner Vorschläge.
- Zimmernummer, Unterschrift und handschriftliches Trinkgeld werden ignoriert.
- Beträge sind Dezimalstrings ohne Währungssymbol; fehlende Werte bleiben
  leer und dürfen nicht erfunden werden.
- Gedruckte Belegzeiten werden als `HH:mm` im 24-Stunden-Format geliefert;
  ohne sichtbare Zeit bleibt das Feld leer.
- Rechnungsbilder liefern einzelne Belastungszeilen, keine Überschriften,
  Zahlungen, Zwischen- oder Endsummen.

## Modelle und Kontingent

Die Einstellungen fragen über die offizielle Models-API nur tatsächlich für
den Schlüssel verfügbare `generateContent`-Modelle ab und zeigen deren
Kontextgrenzen. Googles API stellt über einen API-Schlüssel keinen verlässlichen
Restkontingentwert bereit. Die App verlinkt deshalb auf die offizielle
Rate-Limit-/Nutzungsansicht von Google AI Studio, statt einen Wert vorzutäuschen.

