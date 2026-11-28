# Produktspezifikation

Stand: 28.11.2026

## Kernablauf

1. Aktive Reise in der Übersicht öffnen.
2. Beleg mit Kamera aufnehmen oder vorhandenes Bild auswählen.
3. Online durch einen konfigurierbaren KI-Anbieter auswerten oder manuell
   erfassen.
4. Ergebnis sichtbar prüfen und mit „OK“ bestätigen.
5. Zwischen- oder Endrechnung als eigenen Abgleich erfassen.
6. Automatische Vorschläge kontrollieren und ungeklärte Zeilen manuell
   zuordnen oder als bekannt akzeptieren.

## Navigation

- Das Burgermenü links oben enthält die Reisen und das Anlegen einer neuen
  Reise; die Liste scrollt bei vielen Reisen.
- Das Dreipunktmenü rechts oben enthält Export, Import, Einstellungen und
  Updates.
- Unten wechseln zwei Reiter zwischen „Belege“ und „Abgleich“. Der Abgleich
  ist kein bildschirmfüllender Dialog mehr; die Zurück-Taste führt von einer
  Rechnung zur Übersicht und von dort zu den Belegen.
- Die Übersicht beginnt mit einem kompakten Kopf: Reisename, Zahl der Belege
  und exakte Summe links, die aufgerundete Summe groß rechts. Selbsterklärende
  Beschriftungen wie „Schnelle Übersicht“ entfallen.
- Ein schwebender Kamera-Knopf ist die Hauptaktion. Bild aus der Galerie,
  mehrere Bilder, Ordnerauswahl und manuelle Erfassung liegen im kleinen
  Menü daneben.

## Reisen

- Reisen haben einen Namen, eine unsichtbare Sortierposition, einen
  unveränderlichen Heimatwährungs-Snapshot, mehrere Reisewährungen samt Kurs
  und Modus sowie Standardtrinkgeld mit Währung.
- Jede Reise kann über das Stift-Symbol in der Reiseliste bearbeitet werden.
  Geänderte Währungs-, Kurs- und Trinkgeldvorgaben gelten für neue Belege;
  bestehende Belege behalten ihre historischen Snapshots.
- Im Bearbeitungsdialog kann die Reise nach einer ausdrücklichen Bestätigung
  vollständig aus der App gelöscht werden. Die Bestätigung nennt die Zahl der
  betroffenen Belege und Abgleiche; Galerieoriginale bleiben erhalten.
- Die Reihenfolge ist per Drag-and-drop veränderbar. Sortierpositionen werden
  anschließend lückenlos neu vergeben.
- Der Drag-Griff ist vom Stift für die Reisebearbeitung getrennt, damit
  Auswählen, Bearbeiten und Sortieren nicht miteinander kollidieren.
- Der erste Vorschlag lautet „Reise 1“.

## Geld und Rundung

- Die Einstellungen legen die Heimatwährung für neue Reisen fest. Bestehende
  Reisen behalten ihre Heimatwährung.
- Aktuelle ISO-Währungen sind offline nach Kürzel, Name und Land/Region
  durchsuchbar. Jede Reise enthält die Heimatwährung und beliebig viele weitere
  Reisewährungen; genau eine ist Standard für neue Belege.
- Ein Beleg speichert Betrag, Währung, Kurs-Snapshot, exakten Betrag in der
  Heimatwährung und optionales Trinkgeld mit eigenem Kurs-Snapshot.
- Jede Reisewährung wählt zwischen festem Kurs und täglicher Online-Aktualisierung.
  Schlägt die Online-Abfrage fehl, bleibt der manuell eingestellte Kurs der
  Offline-Fallback.
- Exakte Beträge werden kaufmännisch auf die ISO-Minor-Unit der Heimatwährung gerundet.
- Die prominente Beleganzeige rundet den exakten Gesamtbetrag inklusive
  Trinkgeld immer nach oben auf volle Haupteinheiten der Heimatwährung.
- Die prominente Reisesumme addiert zuerst die centgenauen Beträge und rundet
  erst das Ergebnis nach oben.

## Belegliste

- Jede Belegkarte gliedert sich vertikal in Kopfdaten, Gesamtsumme und Posten.
  Im Kopf stehen die Bildminiatur links und Ort, Datum mit Uhrzeit sowie
  Checknummer rechts; ein Tipp auf die Kopfdaten öffnet den Editor.
- Ein Beleg ohne Ort heißt „Beleg <Datum>-<Uhrzeit>“; die doppelte
  Datumszeile darunter entfällt dann.
- Die zunächst kompakte Summenzeile zeigt mittig nur den aufgerundeten Betrag
  in der Heimatwährung. Sie lässt sich aufklappen und zeigt dann
  Fremdwährungsbetrag, Wechselkurs, Trinkgeld samt Kurs sowie den centgenauen
  Heimatbetrag.
- Die ersten zwei Posten sind immer sichtbar. Weitere Posten werden über eine
  eigene, kurzzeitig dezent pulsierende Aufklappaktion ein- und wieder
  ausgeblendet; innerhalb einer Belegkarte gibt es keine verschachtelte
  Scrollfläche.
- Ein Wischen nach links legt eine rote Löschfläche über die gesamte Kartenhöhe
  frei, löscht aber niemals unmittelbar. Erst ein Tipp auf diese Fläche und die
  anschließende Bestätigung löschen den Datensatz. Beim Scrollen oder Öffnen
  einer anderen Karte schließt sich die Fläche; gleichzeitig kann höchstens
  eine Löschfläche offen sein. Als barrierearme Alternative ist dieselbe
  bestätigte Löschaktion im Belegeditor erreichbar.

## Bilder

- Kameraaufnahmen werden in Originalqualität im Galeriealbum `Bill Check`
  gespeichert.
- Eine optionale speicheroptimierte Ablage wird später angeboten; die
  Auswertung verwendet vorher das Original.
- App-Löschen trennt standardmäßig nur die Verknüpfung und lässt das
  Galerieoriginal bestehen.
- Die primäre Bildauswahl öffnet die normale Systemgalerie (auf Samsung-Geräten
  typischerweise Samsung Gallery). Das ausgewählte Bild wird als dauerhafte
  Importkopie in `Pictures/Bill Check` übernommen; ein Abbruch der Prüfansicht
  entfernt nur diese noch nicht verwendete Kopie.
- Daneben steht eine Ordnerauswahl zur Verfügung. Sie startet nach Möglichkeit
  in `DCIM/Bill Check`.
- Jede Aufnahme und Auswahl wird vor dem Anlegen des Eintrags groß angezeigt
  und ausdrücklich bestätigt. Ein Tipp auf das Bild öffnet auch dort die
  bildschirmfüllende, zoombare Detailansicht.
- Ist ein KI-Anbieter eingerichtet, startet nach „Bild verwenden“ die
  Auswertung sofort im neuen Beleg; sie lässt sich abbrechen. Alternativ
  stellt „Später auswerten“ das Bild in die Hintergrund-Warteschlange der
  Stapelverarbeitung, damit die Erfassung am Tisch nur Sekunden dauert.
- Das gezeigte Bild bleibt erhalten, bis ein Ersatz wirklich vorliegt; ein
  abgebrochenes „Anderes Bild“ verknüpft nie ein gelöschtes Bild.
- Verknüpfte Bilder werden in der Belegliste als Miniatur angezeigt und können
  dort per Tipp bildschirmfüllend geprüft werden. Ersetzen und Lösen erfolgen
  ausschließlich über den Belegeditor.
- Im Belegeditor öffnet ein Tipp auf die Miniatur eine bildschirmfüllende
  Ansicht mit Pinch-Zoom, Verschieben und Doppeltipp-Zoom. Ein eigener
  „Bearbeiten“-Button trennt diese Prüfung klar von Ersetzen und Entknüpfen.
- Kamera und Systemgalerie sind auch direkt im Editor neuer und bestehender
  Belege erreichbar. Noch nicht gespeicherte Felder und Posten bleiben beim
  Wechsel zur Bildprüfung erhalten.
- Ein verknüpftes Bild bietet im Editor den neutralen Einstieg „Bild
  auswerten“. In einem neuen, unveränderten Eintrag werden die besten Treffer
  direkt in das weiterhin editierbare Formular übernommen. Andernfalls stehen
  die erkannten Werte ohne Präfix orange direkt unter den zugehörigen Feldern;
  ein orange hervorgehobener Bereich unmittelbar unter „Text im Bild
  auswählen“ übernimmt oder verwirft die offenen Vorschläge. Er erscheint nur
  nach einer im aktuell geöffneten Editor gestarteten Auswertung.

## Stapelverarbeitung

- Innerhalb der aktiven Reise stehen „Bild“ und „Mehrere Bilder“ nebeneinander;
  „Manuell erfassen“ bleibt als eigene, volle Zeile darunter erreichbar.
- „Mehrere Bilder“ öffnet die normale Systemgalerie mit Mehrfachauswahl. Alle
  gewählten Bilder werden vor der Auswertung dauerhaft in `Pictures/Bill Check`
  importiert und der gerade sichtbaren Reise zugeordnet. Eine zusätzliche
  Reise- oder Ersatzwährungsauswahl gibt es bewusst nicht.
- Die Bilder werden nacheinander ausgewertet, damit ein lokaler KI-Server nicht
  durch parallele Anfragen überlastet wird. Erfolgreiche Ergebnisse werden als
  normale Belege gespeichert; Menge, Posten, Datum und eine tatsächlich
  gedruckte Uhrzeit werden dabei übernommen.
- Fehlende, uneindeutige oder für die Reise nicht verfügbare Währungen sowie
  weitere Auffälligkeiten erzeugen trotzdem einen editierbaren Beleg. Er wird
  in der Liste orange als zu prüfen markiert; bei einer nicht verfügbaren
  Währung nennt der Hinweis das erkannte Kürzel. Die Reise-Standardwährung
  dient bis zur manuellen Korrektur als technischer Platzhalter.
- Der Fortschritt bleibt lokal gespeichert. Fehlgeschlagene Einzelbilder
  lassen sich gezielt wiederholen, ausstehende Bilder abbrechen und ein
  abgeschlossener Status schließen. Nach einem Prozessabbruch wird die
  Warteschlange beim nächsten App-Start fortgesetzt; bereits erzeugte Belege
  werden dabei nicht doppelt angelegt.

## Belegposten

- Ein Beleg kann beliebig viele benannte Einzelposten in seiner
  Fremdwährung enthalten.
- Ist kein Gesamtbetrag eingetragen, wird die Postensumme als Gesamtbetrag
  übernommen.
- Weicht ein eingetragener Gesamtbetrag von der Postensumme ab, wird die
  Differenz sichtbar, das Speichern bleibt wegen Gebühren und Rabatten
  möglich.
- Ein gespeicherter Beleg kann durch Antippen einschließlich Ort,
  Checknummer, Belegdatum, Belegzeit, Gesamtbetrag, Trinkgeldwahl und
  Einzelposten bearbeitet werden. Datum und Uhrzeit aus einer Bilderkennung
  bleiben getrennte sichtbare, korrigierbare Vorschläge.
- Der Belegeditor ist bildschirmfüllend und besitzt einen festen Kopf und
  Aktionsbereich; nur sein Inhalt scrollt und bleibt auch bei geöffneter
  Bildschirmtastatur vollständig erreichbar. Ein verknüpftes Belegbild bleibt
  oben sichtbar und verkleinert sich mit der Tastatur.
- Datum und Uhrzeit haben je eine Auswahl und akzeptieren kurze Eingaben wie
  „1.8.26“, „930“ oder „19.42“. Beträge erscheinen mit allen Nachkommastellen
  und dem Dezimalzeichen der Sprache, etwa „12,50“.
- Das Trinkgeld ist je Beleg als Betrag änderbar; vorbelegt ist das
  gespeicherte oder das Standard-Trinkgeld der Reise.
- Ein ungültiger Postenbetrag wird am Posten markiert, nicht am Gesamtbetrag.
- Für Ort/Restaurant und Postenbezeichnungen zeigt ein Verlaufssymbol die
  zuletzt in derselben Reise verwendeten eindeutigen Texte. Betragsfelder und
  Checknummern erhalten bewusst keine solchen Vorschläge.
- Die Auswahl eines alternativen KI-Kandidaten schützt das betreffende Feld
  vor der späteren Sammelübernahme. Bei konkurrierenden Postenlisten werden
  Kopfdaten und Liste über zwei gleichzeitig sichtbare Schaltflächen getrennt
  und in beliebiger Reihenfolge bestätigt; manuelle Einzelwerte bleiben auch
  bei einer ausdrücklich übernommenen KI-Liste erhalten. Nicht gewünschte
  Vorschläge können ohne eigene „Behalten“-Aktion durch Abbrechen oder
  Speichern ignoriert werden. Aktuelle Posten, die bei der Listenübernahme
  entfallen würden, werden vorher orange und ausdrücklich gekennzeichnet.

## Abgleich

- Jede Zwischen- oder Endrechnung erzeugt einen unabhängigen Abgleichslauf.
- Jeder Lauf berücksichtigt alle noch nicht zugeordneten Belege der Reise,
  auch wenn ihr Datum auffällig ist. Ein bereits in einem anderen Lauf
  zugeordneter Beleg wird weder angezeigt noch automatisch oder manuell
  angeboten; die bestehende Zuordnung wird niemals stillschweigend verschoben.
- Statusfarben: grün korrekt, gelb unsicher, orange Betragsabweichung, rot
  nicht gefunden.
- Eine Rechnungszeile und ein Beleg werden innerhalb der gesamten Reise 1:1
  zugeordnet. Zurücksetzen oder Löschen des besitzenden Abgleichs gibt den
  Beleg für einen anderen Lauf wieder frei.
- Automatischer und manueller Abgleich verwenden einen gewichteten,
  Levenshtein-basierten Trefferwert aus Checknummer, Betrag, Datum und Ort.
  Führende Nullen und eine vorangestellte Kassen-ID verhindern die Zuordnung
  nicht; automatische Treffer verlangen weiterhin centgenauen Betrag,
  passende Währung und einen eindeutigen Abstand zum nächsten Kandidaten.
- Die KI transkribiert das Rechnungsbild unabhängig von den gespeicherten
  Belegen und liefert Einzelzeilen, Roh- und normalisierte Datumswerte sowie
  die gedruckte Rechnungskontrollsumme. Schon eine ungültige KI-Zeile blockiert
  die gesamte atomare Übernahme; vorhandene Daten bleiben erhalten.
- Ganz oben fasst ein Satz die Abweichung zusammen, etwa „Das Hotel berechnet
  12,40 € mehr als Deine Belege“. Gezählt werden alle nicht als bekannt
  akzeptierten Rechnungszeilen gegen die zugeordneten Belege und, wenn die
  Rechnung Daten trägt, die übrigen Belege innerhalb ihres Zeitraums. Bei
  mehreren Währungen wird mit den Reisekursen näherungsweise umgerechnet.
- Darunter stehen vier lokale Kennzahlen-Kacheln für
  Rechnungssumme, Summe der zugeordneten Belege, nicht zugeordnete Belege und
  offene Rechnungsposten. Darunter folgt ein kurzes lokales Fazit: Bei bis zu
  drei Auffälligkeiten nennt es Ort, Datum und Checknummer konkret; größere
  Fehlerbilder werden bewusst zusammengefasst. Darunter werden
  erkannte Rechnungszeilen und sämtliche Belege gemeinsam chronologisch
  dargestellt. Die erkannte Zeilensumme wird lokal mit der gedruckten
  Kontrollsumme verglichen. Nur eine tatsächliche Abweichung wird im Kurzfazit
  erwähnt; eine fehlende zusätzliche Kontrollsumme wird nicht mit einer
  fehlenden Rechnungssumme verwechselt.
- Rechnungssumme, Summe der zugeordneten Belege und einzelne Rechnungszeilen
  zeigen bei einer von der Heimatwährung abweichenden Währung zusätzlich den
  näherungsweise umgerechneten Heimatwährungsbetrag. Grundlage sind die
  aktuell in der Reise hinterlegten Kurse; die Zusammenfassung weist darauf
  hin. Fehlt ein verlässlicher Kurs, wird kein scheinbar genauer Betrag
  angezeigt.
- Gibt es neben stimmigen Einträgen Auffälligkeiten, zeigt die Liste zunächst
  nur diese; ein Filter „Nur Auffälligkeiten (n)“ schaltet auf alle Einträge.
- Ein Tipp auf eine Rechnungszeile öffnet direkt die Belegauswahl.
- Das Rechnungsbild kann mit derselben Kamera-App wie Belege fotografiert oder
  aus der Galerie gewählt werden.
- Löschen einer Rechnungszeile und „Zuordnungen zurücksetzen“ lassen sich über
  „Rückgängig“ im Hinweis unten zurücknehmen.
- Eine Rechnungszeile zeigt im Normalzustand nur Status, Beschreibung,
  Originalbetrag, gegebenenfalls Heimatwährungsbetrag, Zuordnung und
  Trefferwert. Bearbeiten, Löschen, Zuordnen oder Lösen sowie
  „bekannt/akzeptiert“ liegen zustandsabhängig in einem `…`-Menü.
- Die Beschreibung wiederholt keine darin erkannte Rechnungsnummer. Die
  Metadaten stehen immer in zwei stabilen, einzeiligen Gruppen: zuerst Datum
  und Rechnungsnummer, darunter Originalbetrag und gegebenenfalls der
  näherungsweise umgerechnete Heimatwährungsbetrag.
- Nach dem lokalen Abgleich kann die Cloud-KI aus den bereits geprüften Fakten
  eine gespeicherte, verständliche Zusammenfassung formulieren. Sie ist in der
  kompakten Übersicht optional aufklappbar. Ohne API-Key bleiben das lokale
  Kurzfazit und sämtliche Einträge vollständig nutzbar.
- Die Bezeichnung einer Rechnung ist in Übersicht und Detailkopf ausdrücklich
  gekennzeichnet und im Detail bearbeitbar. Eine Bildauswertung verändert
  diese vom Nutzer vergebene Bezeichnung nicht.
- Fremde oder absichtlich nicht protokollierte Posten können als
  „bekannt/akzeptiert“ markiert werden.
- Zuordnungen können zurückgesetzt, der Lauf neu ausgewertet oder der gesamte
  Abgleich gelöscht werden.

## Offline und KI

- Alle gespeicherten Daten und die manuelle Eingabe funktionieren offline.
- Gemini ist der erste Cloud-Anbieter; die Architektur bleibt für OpenAI und
  weitere Anbieter offen. Ein eigener, OpenAI-kompatibler KI-Server ist die
  zweite Wahl; die Einstellungen zeigen nur die Felder des gewählten Anbieters.
- API-Schlüssel werden mit Android Keystore verschlüsselt und können in den
  Einstellungen wieder entfernt werden.
- Verfügbare Gemini-Modelle und Kontextgrenzen sind abfragbar. Da Gemini kein
  Restkontingent über den API-Schlüssel liefert, führt ein Link zur
  Rate-Limit-/Nutzungsansicht in Google AI Studio.
- Bei Belegen enthält „Ort/Restaurant“ nur den konkreten Bewirtungsort, nicht
  Hotelname, Stadt oder Adresse.
- Die erwartete Belegwährung dient der KI nur als Kontext, nicht als Fallback.
  Ohne sichtbaren, eindeutigen Währungshinweis bleibt das Erkennungsergebnis
  leer. Erkannte Währungen und fehlende Erkennung werden im Editor auch bei
  Übereinstimmung mit der aktuellen Auswahl sichtbar ausgewiesen.
- Die lokale OCR-Bausteinhilfe erkennt Text offline. Nach Wahl eines Zielfelds
  können einzelne Wörter oder Beträge per Tipp kontrolliert übernommen und bei
  Textfeldern aneinandergefügt werden. Nach einer solchen Ergänzung stehen
  sichtbarer Ausschnitt und Cursor am neuen Textende; eine normale manuelle
  Cursorposition wird bei der Tastatureingabe nicht überschrieben. Lange Orts-
  und Postentexte brechen vollständig auf sichtbare Zeilen um, damit jede
  Cursorposition ohne horizontales Randscrollen erreichbar bleibt.

## Darstellung

- Beim ersten App-Start wird die aktuelle helle oder dunkle Systemdarstellung
  als Anfangswert übernommen.
- Danach ist Hell oder Dunkel ausdrücklich in den Einstellungen wählbar und
  bleibt unabhängig von späteren Systemwechseln gespeichert.

## Sicherung und Export

- CSV und PDF dienen Bericht und Austausch.
- `.billcheck` ist ein vollständiges, selektiv exportier- und importierbares
  Sicherungsarchiv einschließlich Bilder und Abgleichstatus.
- Mehrere Reisen können beim Export und Import ausgewählt werden.
- Ein CSV-Bericht enthält Reise-, Beleg- und Abgleichübersichten ohne Bilder
  und Einzelposten. Beim erneuten Import entsteht wieder eine bedienbare
  Abgleichansicht.
- Importierte Reisen sind neue Datensätze; Namenskollisionen werden mit einem
  sichtbaren „(Import)“-Zusatz aufgelöst.
