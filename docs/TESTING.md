# Testing without resetting the phone

Use a **debug build** (`assembleDebug`, package `oblivion.v2.debug`).

1. Open the app → **Test & Protokoll** (button at the bottom of the dashboard) → switch
   **Testmodus** ON. Triggers now run completely normally, but the final `wipeData()` is replaced by a log
   line (`TESTMODUS: Das Handy WÜRDE jetzt gelöscht – es wurde NICHTS gelöscht`). The dashboard shows a
   banner while it is on. This switch does not exist in release builds.
2. Read the log: in the same screen (newest line on top, with a legend and a "current state" card),
   or on a PC with `./scripts/watch-log.sh` (live), `./scripts/watch-log.sh file` (persistent file,
   also contains lines written before the first unlock).

## How to read the log

Every line has four columns, the same for every feature:

    time            | area                  | what         | details
    15.11. 14:03:12 | Inaktivitäts-Löschung | AUSGELÖST    | Wecker ... hat geklingelt · Handy: entsperrt · ...
    15.11. 14:03:12 | Inaktivitäts-Löschung | ENTSCHEIDUNG | LÖSCHEN – Frist abgelaufen (Wecker)
    15.11. 14:03:12 | Löschung              | ANGEFORDERT  | Grund: Inaktivitäts-Frist (Wecker) · Geräteadmin: ja · Testmodus: JA
    15.11. 14:03:12 | Löschung              | TESTMODUS    | Das Handy WÜRDE jetzt gelöscht – es wurde NICHTS gelöscht

"what" is always one of a small vocabulary:

| what | meaning |
|---|---|
| EINGESCHALTET / AUSGESCHALTET | you switched a function on / off |
| BEREIT / NICHT BEREIT | alarm or detector is set up and waiting / not |
| AUSGELÖST | something happened that could lead to a wipe |
| ENTSCHEIDUNG | the result: `LÖSCHEN – reason` or `Keine Löschung – reason` |
| ANGEFORDERT, TESTMODUS, AUSFÜHRUNG, AUSGEFÜHRT, NICHT AUSGEFÜHRT | the wipe itself |
| EREIGNIS | information (restart, unlock, ...) |
| WARNUNG / FEHLER | something is wrong |

A working trigger always tells the same story: **AUSGELÖST → ENTSCHEIDUNG: LÖSCHEN → ANGEFORDERT → TESTMODUS**.
`Handy: noch nicht entsperrt seit Neustart` in a line means *Before First Unlock*;
`Energiesparmodus: an` / `Ruhezustand: an` show battery saver / Doze.
The log never contains PINs, passwords or typed characters. Developer details go to a different logcat tag
(`OblivionDev`) and are not part of this log.

## Checklist (each line: read the log, no reset needed)

| Test | Expected in the log |
|---|---|
| Grant device admin | `Geräteadmin | EINGESCHALTET` |
| **Remove** device admin in Settings | `Geräteadmin | WARNUNG ... NICHT gelöscht`, `AUSGESCHALTET`; phone is NOT wiped |
| Switch the accessibility service off | `Wächter | WARNUNG | Bedienungshilfe wurde ausgeschaltet ...`; no wipe |
| Guard on, type the duress PIN on the lock screen | `Wächter | AUSGELÖST | Notfall-PIN ...` → `ENTSCHEIDUNG: LÖSCHEN` → `Löschung | TESTMODUS` |
| Guard on, lock and unlock a few times | `Wächter | EREIGNIS | Sperrbildschirm-Sitzung zu Ende ...: N Eingaben gesehen, davon M Tasten` (N>0 proves events arrive) |
| Duress password (needs "Show passwords" on; Android Settings → Privacy) | `Wächter | AUSGELÖST | Notfall-Passwort ...` once all characters but the last were typed and one more key follows |
| Inactivity wipe: activate with 1 hour, set the phone clock +1 h | `BEREIT | Wecker gestellt für ...`, then `AUSGELÖST` → `LÖSCHEN – Frist abgelaufen` → `TESTMODUS` |
| Inactivity wipe: unlock the phone | `EREIGNIS | Handy entsperrt: Countdown startet neu ...` |
| Scheduled wipe 2 min ahead | `BEREIT | Wecker gestellt für ...`, then `AUSGELÖST` → `LÖSCHEN – geplante Zeit erreicht` |
| Scheduled wipe, cancel before the time | `AUSGESCHALTET | Plan gelöscht`; at the old time nothing fires |
| **Before First Unlock**: arm a timer 5 min ahead, restart, do NOT unlock | `EREIGNIS | Handy gestartet (noch nicht entsperrt)`, later `AUSGELÖST ... Handy: noch nicht entsperrt seit Neustart` |
| Battery saver ON / Doze (`adb shell dumpsys deviceidle force-idle`) | `AUSGELÖST` still arrives; the line shows `Energiesparmodus: an` / `Ruhezustand: an` |
| App update (`adb install -r`) | `EREIGNIS | App wurde aktualisiert`, timers set again |
| App crash (debug build) | `App | FEHLER | ABSTURZ der App: <Exception> · <Datei:Zeile> ← ...` in "Test & Protokoll" |

After a real wipe the log is gone with the phone. So do the real wipe test once at the end with test mode
OFF, streaming `./scripts/watch-log.sh` and checking the last lines (`AUSFÜHRUNG | Löschbefehl wird JETZT ...`).
