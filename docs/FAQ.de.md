# Oblivion V2: Überblick, Anleitung und FAQ (Deutsch)

## Kurzfassung

Oblivion V2 ist eine Android-App, die dein Handy auf **Werkseinstellungen zurücksetzt**, wenn du es
nicht mehr selbst schützen kannst, zum Beispiel bei Diebstahl, Beschlagnahme oder Zwang. Dafür gibt
es **mehrere voneinander unabhängige Auslöser**:

| Auslöser | Kurz erklärt |
|---|---|
| **Notfall-PIN** | Du tippst eine besondere PIN auf dem Sperrbildschirm. Das Handy löscht sich sofort. |
| **Notfall-Passwort** *(experimentell)* | Dasselbe für Handys mit Passwort und Tastatur. |
| **Inaktivitäts-Löschung** | Du entsperrst das Handy länger als die eingestellte Zeit nicht. Es löscht sich von selbst. |
| **Geplante Löschung** | Das Handy löscht sich zu einem Zeitpunkt, den du vorher festgelegt hast. |

Die App ist **komplett offline** (keine Internet-Berechtigung), sammelt nichts und läuft ohne Konto.
**Eine Löschung ist endgültig.** Teste alles mit einer Debug-Version im Testmodus (Abschnitt 5),
bevor du dich darauf verlässt.

**Was Oblivion nicht kann:** Ein ausgeschaltetes Handy schützen (dann läuft keine Software),
externe SD-Karten löschen, oder gegen Angreifer helfen, die dein Handy schon entsperrt in der Hand
haben. Mehr in Abschnitt 8.

Dieses Projekt ist ein **Fork** von [lethe-labs/oblivion-v2](https://github.com/lethe-labs/oblivion-v2).
Gegenüber dem Original sind SMS-, USB-, Sprach- und Decoy-Auslöser sowie die „Längen-Falle“ und
„nach X falschen Eingaben löschen“ **entfernt**, weil sie das Handy versehentlich löschen konnten.

---

## 1. Die Funktionen einzeln

### Startseite
Zeigt oben, **wie viele Auslöser aktiv** sind, und darunter Karten für Wächter, Inaktivitäts-Löschung
und Geplante Löschung mit ihrem Status. Ganz oben steht der Zustand des **Geräteadministrators**
(das Recht, das Handy zu löschen). Bei Bedarf erscheinen farbige Hinweise: Akku-Optimierung,
„genaue Wecker“ nicht erlaubt, „Erweiterter PIN-Schutz“ an. Unten wählst du die **Sprache**.

### App-Sperre
Die App selbst ist hinter Fingerabdruck, Gesicht oder deiner Handy-PIN versteckt und sperrt sich
nach 1 Minute ohne Benutzung wieder. Jede erfolgreiche Entsperrung zählt auch für die
Inaktivitäts-Löschung als „ich bin da“.

### Wächter (Sperrbildschirm)
Der Wächter beobachtet **nur den Sperrbildschirm** (nicht deine anderen Apps) über eine
Bedienungshilfe. Ein **Hauptschalter** schaltet alle Funktionen darunter zusammen ein oder aus.
Ist die Bedienungshilfe aus, zeigt die App das an und erklärt, wie du sie einschaltest. Es wird
dann **nichts gelöscht**, der Wächter ist nur unwirksam.

**Notfall-PIN.** Wird genau diese PIN auf dem **Zahlenfeld** des Sperrbildschirms eingegeben, löscht
sich das Handy sofort, ohne „OK“.
- Mindestens 4 Ziffern.
- Beim Speichern gibst du einmal deine **echte Entsperr-PIN** ein. Sie wird nur verglichen, nie
  gespeichert. Ist die Notfall-PIN das **Ende** deiner echten PIN (echt `981234`, Notfall `1234`),
  würde jedes normale Entsperren löschen. Das lehnt die App ab.
- Ändert sich deine echte PIN später, speichere die Notfall-PIN neu.
- Der „Erweiterte PIN-Schutz“ (Pixel) muss aus sein, sonst sieht der Wächter die Tasten nicht.

**Notfall-Passwort (experimentell).** Für ein Handy mit Passwort und **Tastatur**.
- Android muss „**Passwörter anzeigen**“ erlauben. Die App zeigt im Passwort-Bereich einen Knopf,
  der zu der Einstellung springt (Einstellungen → Datenschutz).
- Android zeigt dem Wächter das **letzte** Zeichen nie rechtzeitig. Deshalb löst das Passwort aus,
  sobald **alle Zeichen bis auf das letzte** stimmen und danach irgendein Zeichen getippt wird.
  Bei `abcd` genügt also `abcX`.
- Auch hier prüft die App beim Speichern gegen dein echtes Passwort und lehnt Überschneidungen ab.
- Ob es auf deinem Handy klappt, hängt vom Gerät ab. Ein früher gespeichertes Passwort musst du
  nach einem App-Update einmal neu speichern.

### Inaktivitäts-Löschung
Das Handy löscht sich, wenn du es für die eingestellte Zeit (1 Stunde bis 60 Tage) nicht entsperrst.
1. Stunden oder Tage wählen, Zahl eintippen. Darunter steht, wann gelöscht würde.
2. „Inaktivitäts-Löschung aktivieren“ und bestätigen. Erst dann läuft der Countdown.
3. Jedes **Entsperren des Handys** und jedes **Öffnen von Oblivion** startet ihn neu.
4. Ändern: neue Zahl und „Neuen Zeitraum übernehmen“ (startet den Countdown neu). „Ausschalten“ stoppt ihn.

Der Status zeigt das letzte Entsperren, den Löschzeitpunkt und die Restzeit. Zeit, in der das
Handy aus war, **zählt mit**. Ein genauer Wecker löst zur Frist aus, alle 15 Minuten prüft die App
zusätzlich als Absicherung.

### Geplante Löschung
Datum und Uhrzeit in der Zukunft wählen (mindestens 1 Minute Vorlauf), „Löschung planen“,
bestätigen. Zum **Abbrechen** brauchst du Fingerabdruck, Gesicht oder PIN. War das Handy zur
geplanten Zeit aus, wird beim Einschalten sofort gelöscht.

### Sprache
Deutsch (Standard), English, Français. Auswahl unten auf der Startseite.

### Version
Ganz unten auf der Startseite steht die installierte Version, zum Beispiel `Version 13.12 (4)`.
Sie steht außerdem in der ersten Protokollzeile jedes App-Starts. Die Versionsnummer wird **von Hand**
in `app/build.gradle` gepflegt (`versionName` zum Lesen, `versionCode` als ganze Zahl). Sie hängt
nicht von Git ab. Erhöhe `versionCode` bei jeder Version, die du über eine ältere installieren
willst, sonst verweigert Android das Update.

### Test & Protokoll (nur Debug-Version)
Testmodus, Zustandsübersicht, Legende und das Protokoll aller Auslöser, siehe Abschnitt 5.

---

## 2. Einrichten

**1. Installieren.** APK installieren und Oblivion öffnen (Bildschirmsperre nötig).

**2. Geräteadministrator.** Auf der Startseite oben „Aktivieren“. Ohne dieses Recht kann nichts löschen.

**3. Bedienungshilfe** (nur für den Wächter): Wächter öffnen, „Bedienungshilfen öffnen“, „Oblivion“
einschalten. *Ausgegraut?* Android sperrt Apps außerhalb des Play Stores zunächst:
1. Im Wächter „**App-Info öffnen**“ tippen.
2. Oben rechts Menü (drei Punkte) → „**Eingeschränkte Einstellungen zulassen**“.
3. Zurück und die Bedienungshilfe einschalten.

**4. Akku.** Der Hinweis auf der Startseite führt zur Ausnahme von der Akku-Optimierung. Erlauben,
sonst kann der Energiesparmodus Hintergrundarbeit ausbremsen.

**5. Genaue Wecker.** Erscheint ein Hinweis dazu, die Erlaubnis geben. Sonst kann eine zeitgesteuerte
Löschung ein paar Minuten zu spät kommen.

---

## 3. Auslöser einrichten: Reihenfolge, die sich bewährt

1. Geräteadmin erteilen, Bedienungshilfe, Akku-Ausnahme (Abschnitt 2).
2. **Zuerst im Testmodus** (Debug-Version) einrichten und testen.
3. Erst danach mit einer normalen Version scharf schalten.

## 4. Typische Stolpersteine

- *„Oblivion“ ist in den Bedienungshilfen ausgegraut* → „Eingeschränkte Einstellungen zulassen“ (Abschnitt 2, Schritt 3).
- *Die Notfall-PIN wird nicht erkannt* → „Erweiterter PIN-Schutz“ aus? Bedienungshilfe an? Hauptschalter an?
- *Das Notfall-Passwort wird nicht erkannt* → „Passwörter anzeigen“ an? Das Passwort neu speichern?
- *Wecker kommen spät* → Akku-Ausnahme und „genaue Wecker“ erlauben.

---

## 5. Testen, ohne das Handy zurückzusetzen

Nur mit einer **Debug-Version** (`assembleDebug`, Paket `oblivion.v2.debug`).

1. Startseite unten **„Test & Protokoll“** öffnen und den **Testmodus** einschalten. Alle Auslöser
   laufen jetzt normal, nur das echte Löschen wird durch eine Protokollzeile ersetzt. Auf der
   Startseite erscheint ein oranger Hinweis.
2. Auslöser testen und im Protokoll nachlesen.
3. Am PC zeigt `./scripts/watch-log.sh` das Protokoll live.

**So liest du das Protokoll.** Jede Zeile hat vier Spalten: Uhrzeit | Bereich | Was | Einzelheiten.
Ein funktionierender Auslöser erzählt immer dieselbe Geschichte:
**AUSGELÖST → ENTSCHEIDUNG: LÖSCHEN → ANGEFORDERT → TESTMODUS.** Die Wörter: EINGESCHALTET /
AUSGESCHALTET (du hast geschaltet), BEREIT (Wecker oder Wächter wartet), AUSGELÖST, ENTSCHEIDUNG
(„LÖSCHEN“ oder „Keine Löschung“ mit Grund), ANGEFORDERT / TESTMODUS / AUSGEFÜHRT (das Löschen),
EREIGNIS (Information), WARNUNG / FEHLER. In den Zeilen steht auch, in welchem Zustand das Handy
war (zum Beispiel „noch nicht entsperrt seit Neustart“ oder „Energiesparmodus: an“). Es werden nie
PINs, Passwörter oder getippte Zeichen protokolliert. Die komplette Checkliste steht in
[TESTING.md](TESTING.md).

Den **echten** Löschtest machst du einmal am Ende ohne Testmodus, mit laufendem `watch-log.sh`,
weil das Protokoll auf dem Handy mit gelöscht wird.

---

## 6. App entfernen

Solange Oblivion Geräteadministrator ist, lässt es sich nicht deinstallieren.

1. Einstellungen → Sicherheit → Weitere Sicherheitseinstellungen → Geräteadministrator-Apps (der
   Pfad hängt vom Handy ab) → „Oblivion“ → „Deaktivieren“. **Das löscht nichts.**
2. Dann normal deinstallieren.

*Ausgegraut?* Abgesicherter Modus versuchen (Ausschalten-Menü gedrückt halten → Neustart im
abgesicherten Modus). Per adb geht `adb shell dpm remove-active-admin
oblivion.v2.debug/oblivion.v2.core.admin.DeviceAdminReceiver` nur, wenn die App
`android:testOnly="true"` hat. Letzter Ausweg bei einem Testhandy: Zurücksetzen.

---

## 7. Technik in Kürze

- **Ein einziger Ort löscht**: `WipeGateway.wipeNow()` ruft `DevicePolicyManager.wipeData()`. Jeder
  Auslöser geht dort durch, deshalb ist das Protokoll vollständig und der Testmodus zuverlässig.
- **Zeit-Auslöser** nutzen exakte Wecker (`setExactAndAllowWhileIdle`) mit Ersatz, wenn Android sie
  nicht erlaubt. Beim Auslösen wird die gespeicherte Einstellung **noch einmal geprüft**: Ein alter
  oder zu früher Wecker löscht nie.
- **Neustart und Update**: Wecker gehen dabei verloren, deshalb setzen Empfänger sie wieder. Sie
  laufen schon **vor dem ersten Entsperren** („Direct Boot“).
- **Einstellungen** liegen im geräte-geschützten Speicher (nötig für Direct Boot), die Notfall-Codes
  nur als gesalzener PBKDF2-Hash (100 000 Runden). Keine Verschlüsselung darüber hinaus.
- **Zielversion 33** mit Absicht: Ab Android 14 verweigert `wipeData()` Apps, die Version 34+
  anpeilen und nicht Device Owner sind.
- **Wächter**: Bedienungshilfe nur für `com.android.systemui`, Ereignis-Verzögerung 0. Das
  Notfall-Passwort merkt sich pro Stelle im Feld, welches Zeichen lesbar war, und vergleicht über
  einen zweiten Hash den Anfang ohne das letzte Zeichen.

---

## 8. Grenzen (ehrlich)

- **Ausgeschaltetes Handy:** Es läuft keine Software. Wer das Handy ausschaltet oder in eine
  Funkabschirmung legt, bevor ein Auslöser feuert, umgeht Oblivion. Dann schützt nur Androids
  eigene Verschlüsselung.
- **Zwangsstopp** der App (braucht ein entsperrtes Handy) löscht ihre Wecker, bis sie wieder geöffnet wird.
- **Akku-Verwaltung** mancher Hersteller (Xiaomi, Huawei, Samsung, Oppo …) kann Hintergrundarbeit
  beenden. Akku-Ausnahme erlauben und auf deinem Gerät testen.
- **Uhr stellen:** Inaktivitäts- und Geplante Löschung nutzen die Systemuhr. Wird sie weit nach vorn
  gestellt, läuft der Countdown ab.
- **Bildschirmaufnahme ist erlaubt** (scrcpy, Screenshots, Vorschau im App-Wechsler). Das ist für
  Demos gewollt. Wer es sperren will, setzt `FLAG_SECURE` in `MainActivity.onCreate`.
- **Externe SD-Karten** werden nicht gelöscht.
- **Nicht im Play Store**, weil die Bedienungshilfe dort nur echten Bedienungshilfe-Apps erlaubt ist.
- **Das Notfall-Passwort** ist experimentell und hängt vom Handy ab.

---

## 9. Häufige Fragen

**Löscht sich das Handy, wenn ich Geräteadmin oder Bedienungshilfe ausschalte?** Nein. Die Auslöser
sind dann nur wirkungslos, und die App zeigt es an. (Frühere Versionen haben dabei gelöscht.)

**Gibt es „nach X falschen Eingaben löschen“?** Nein. Entfernt, weil es sich versehentlich auslösen kann.

**Funktioniert es nach einem Neustart, bevor ich entsperrt habe?** Dafür ist es gebaut. Auf jedem
Handy getestet ist es nicht. Prüf es mit dem Testmodus, das Protokoll zeigt den Zustand.

**Und im Energiesparmodus?** Die Wecker feuern auch dort. Die Akku-Ausnahme ist trotzdem empfohlen.

**Was wird gelöscht?** Alles auf dem internen Speicher (Werkseinstellungen), ohne Vorwarnung.

**Wo sind meine Einstellungen, sind sie verschlüsselt?** Im geschützten Speicher der App, geschützt
durch Androids eigene Verschlüsselung. Notfall-Codes liegen nur als Hash vor.

**Wie ändere ich die Sprache?** Unten auf der Startseite.

**Welche Version ist installiert?** Ganz unten auf der Startseite (und im Protokoll). Gepflegt wird sie in `app/build.gradle`.

**Ist das legal?** Das hängt von deinem Land und deiner Lage ab. Beweismittel in laufenden
Verfahren zu vernichten kann strafbar sein. Lies „Intended audience“ in der [README](../README.md).

---

## 10. Glossar

- **Geräteadministrator:** Androids Recht, das Handy zu verwalten und zu löschen.
- **Bedienungshilfe:** Dienst, der Bildschirm-Ereignisse lesen darf. Oblivion nutzt ihn nur für den Sperrbildschirm.
- **Direct Boot / vor dem ersten Entsperren:** Zeit nach dem Neustart, bevor du die Bildschirmsperre
  zum ersten Mal eingegeben hast.
- **Doze:** Androids Tiefschlaf, in dem Hintergrundarbeit gebremst wird.
- **Testmodus:** Debug-Funktion, die das echte Löschen nur protokolliert.
