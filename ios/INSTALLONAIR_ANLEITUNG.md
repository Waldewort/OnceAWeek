# OnceAWeek auf iPhone & iPad über InstallOnAir installieren (Fehler „Integrität nicht verifiziert“ beheben)

## Warum erscheint diese Fehlermeldung?

> **„OnceAWeek“ kann nicht installiert werden**
> *Diese App kann nicht installiert werden, da ihre Integrität nicht verifiziert werden konnte.*

iOS blockiert auf jedem normalen iPhone eine Over-the-Air-Installation (InstallOnAir, Diawi usw.), **wenn mindestens eine der folgenden Bedingungen nicht erfüllt ist**:

1. **Die `.ipa` war unsigniert** *(das war bisher der Hauptgrund!)* – der alte GitHub-Workflow `Build iOS IPA (Unsigned)` baut eine unsignierte IPA für AltStore/SideStore/Sideloadly. InstallOnAir lädt sie zwar hoch, aber iOS verweigert die Installation sofort.
2. **Die UDID genau dieses iPhones fehlt** im eingebetteten **Ad-Hoc-Provisioning-Profil** (`embedded.mobileprovision`).
3. **Falsches Profil** – es wurde ein *App-Store*-Profil statt eines *Ad-Hoc*-Profils verwendet.
4. **Zertifikat und Profil passen nicht zusammen**, oder eines von beiden ist abgelaufen bzw. widerrufen.
5. **Der Entwicklermodus ist auf dem iPhone aus** (iOS 16/17/18+).
6. Der InstallOnAir-Link wurde in WhatsApp/Mail/Telegram statt direkt in **Safari** geöffnet.

---

## Welche Variante brauchst du?

| Deine Situation | Richtiges Tool | Kosten |
| --- | --- | --- |
| **Du hast einen Apple Developer Account** (Paid Program) | **InstallOnAir** + Workflow `Build iOS IPA (Signiert für InstallOnAir)` *(Weg 1 unten)* | 99 $/Jahr |
| **Du hast KEINEN bezahlten Apple Developer Account** | **Sideloadly**, **SideStore / AltStore** oder **Xcode** *(Weg 2 unten)* | **0 €** |

> **Wichtige Ehrlichkeit:** Es ist auf einem unjailbreakten iPhone **technisch unmöglich**, eine unsignierte `.ipa` oder eine App mit kostenloser Apple-ID über InstallOnAir zu installieren. Das erzwingt Apple auf Betriebssystem-Ebene.

---

## Alle bereitgestellten Dateien in diesem Projekt

| Datei | Zweck |
| --- | --- |
| `.github/workflows/ios-build-installonair.yml` | GitHub Action: baut eine **vollständig signierte Ad-Hoc-IPA** für InstallOnAir, prüft Zertifikat, Profil, Ablaufdatum, `codesign` und optional die iPhone-UDID automatisch |
| `.github/workflows/ios-build.yml` | GitHub Action: baut eine unsignierte IPA (für kostenlose Installation via AltStore / SideStore / Sideloadly) |
| `ios/OnceAWeek/ExportOptions-AdHoc.plist` | Export-Konfiguration für Ad-Hoc (`release-testing`) |
| `ios/OnceAWeek/ExportOptions-Development.plist` | Export-Konfiguration für Development-Profile (`debugging`) |
| `ios/OnceAWeek/sign_and_export_ipa.sh` | Ein-Befehl-Skript für macOS zum lokalen Signieren & Exportieren |
| `ios/OnceAWeek/verify_ipa.sh` | Prüfskript für jede `.ipa` (erkennt sofort fehlende Signatur, App-Store-Profil, abgelaufenes Profil oder fehlende iPhone-UDID) |
| `ios/OnceAWeek/Assets.xcassets/AppIcon.appiconset/AppIcon.png` | 1024×1024-App-Icon ohne Transparenz (von Xcode & iOS gefordert) |
| `ios/OnceAWeek/Info.plist` & `Sources/Network/SyncSchedule.swift` | Dynamische `$(PRODUCT_BUNDLE_IDENTIFIER).sync` BGTask-ID (funktioniert mit jeder eigenen Bundle-ID!) + `ITSAppUsesNonExemptEncryption = false` |

---

# Weg 1: Über InstallOnAir installieren (mit Apple Developer Account)

### Schritt 1: Die UDID jedes iPhones herausfinden
Du brauchst die eindeutige Geräte-ID (**UDID**) von jedem iPhone/iPad, auf dem OnceAWeek installiert werden soll:

- **Mac (Finder):** iPhone per Kabel verbinden → iPhone im Finder anklicken → oben unter dem Namen (wo Speicher/iOS-Version steht) so oft klicken, bis **UDID** erscheint → Rechtsklick → *UDID kopieren*.
- **Windows (Apple Devices / iTunes):** iPhone per Kabel verbinden → auf die Seriennummer klicken, bis **UDID** erscheint → `Strg+C`.
- **Ohne Computer direkt auf dem iPhone (Safari):** Öffne z. B. `https://udid.tech` oder `https://get.udid.io` in **Safari**, lade das kleine Info-Profil, gehe zu *Einstellungen → Profil geladen → Installieren*, und kopiere die angezeigte UDID. *(Das Profil kannst du danach wieder löschen.)*

---

### Schritt 2: Bundle-ID (Identifier) im Apple Developer Portal anlegen
1. Öffne [developer.apple.com/account](https://developer.apple.com/account) → **Certificates, Identifiers & Profiles** → **Identifiers** → **`+`**.
2. Wähle **App IDs** → **App** → *Continue*.
3. **Description:** `OnceAWeek`
4. **Bundle ID:** Wähle **Explicit** und trage eine eindeutige ID ein, z. B.:
   - `com.aistudio.onceaweek.mpxkqz` *(oder, falls schon vergeben, z. B. `de.deinname.onceaweek`)*
   - **Keine Sonder-Capabilities nötig!** (Push, iCloud, App Groups usw. NICHT anhaken – OnceAWeek braucht sie nicht.)
5. **Continue → Register**.
6. Notiere dir außerdem deine **10-stellige Team ID** (steht rechts oben unter deinem Namen / unter *Membership Details*).

---

### Schritt 3: iPhone-UDID(s) registrieren
1. Links auf **Devices** → **`+`**.
2. **Platform:** `iOS, iPadOS`
3. **Device Name:** z. B. `Mein iPhone`
4. **Device ID (UDID):** Füge die kopierte UDID aus Schritt 1 ein.
5. **Continue → Register**.
   *(Wiederhole das für alle Freunde, die über InstallOnAir installieren sollen. Bis zu 100 iPhones pro Jahr.)*

---

### Schritt 4: Apple Distribution Zertifikat als `.p12` erstellen

#### Variante 4A: Auf einem Mac (am einfachsten)
1. Öffne **Schlüsselbundverwaltung** (*Keychain Access*).
2. Menü oben: **Schlüsselbundverwaltung → Zertifikatsassistent → Zertifikat von einer Zertifizierungsstelle anfordern…**
3. Deine E-Mail eingeben, Name beliebig, **Auf der Festplatte sichern** wählen → `CertificateSigningRequest.certSigningRequest` speichern.
4. Im Apple Developer Portal unter **Certificates → `+`** → **Apple Distribution** wählen → *Continue* → CSR-Datei hochladen → **`.cer`-Datei herunterladen**.
5. Doppelklick auf die heruntergeladene `.cer`-Datei (sie wird in den Schlüsselbund importiert).
6. In Schlüsselbundverwaltung links **Meine Zertifikate** wählen → **Apple Distribution: …** mit dem kleinen Pfeil **aufklappen**, sodass auch der **private Schlüssel** darunter sichtbar ist!
7. **Rechtsklick auf das Zertifikat → „… exportieren“** → Format **Persönlicher Datenaustausch (.p12)** → vergib ein starkes Passwort → speichere als `OnceAWeek.p12`.

#### Variante 4B: Ohne Mac (Windows/Linux mit `openssl`)
```bash
# 1. Privaten Schlüssel + CSR erzeugen
openssl genrsa -out oaw_dist.key 2048
openssl req -new -key oaw_dist.key -out oaw_dist.csr -subj "/emailAddress=DEINE_MAIL@example.com/CN=OnceAWeek/C=DE"
```
1. Lade `oaw_dist.csr` im Apple Developer Portal unter **Certificates → `+` → Apple Distribution** hoch und lade `distribution.cer` herunter.
2. Konvertiere beides zu `.p12`:
```bash
# 2. Zertifikat in PEM umwandeln & als .p12 verpacken
openssl x509 -in distribution.cer -inform DER -out oaw_dist.pem
openssl pkcs12 -export -inkey oaw_dist.key -in oaw_dist.pem -out OnceAWeek.p12
# Passwort merken! Das brauchst du für IOS_CERTIFICATE_PASSWORD.
```
*(Tipp für Windows: `openssl` ist in „Git Bash“ automatisch vorinstalliert!)*

---

### Schritt 5: Ad-Hoc Provisioning-Profil (`.mobileprovision`) erstellen
1. Im Apple Developer Portal links auf **Profiles** → **`+`**.
2. **GANZ WICHTIG:** Wähle unter *Distribution* → **Ad Hoc** *(NICHT „App Store Connect“!)*.
3. **App ID:** Wähle genau die Bundle-ID aus Schritt 2.
4. **Certificates:** Wähle genau das Apple-Distribution-Zertifikat aus Schritt 4.
5. **Devices:** Hake **ALLE** iPhones/iPads an, auf denen OnceAWeek installiert werden soll!
6. **Profile Name:** z. B. `OnceAWeek AdHoc`.
7. **Generate → Download** → speichere `OnceAWeek_AdHoc.mobileprovision`.

---

### Schritt 6: Dateien in Base64 umwandeln

**macOS:**
```bash
base64 -i OnceAWeek.p12 | tr -d '\n' | pbcopy
# -> jetzt in GitHub Secret IOS_CERTIFICATE_P12_BASE64 einfügen (Cmd+V)

base64 -i OnceAWeek_AdHoc.mobileprovision | tr -d '\n' | pbcopy
# -> jetzt in GitHub Secret IOS_PROVISIONING_PROFILE_BASE64 einfügen (Cmd+V)
```

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("OnceAWeek.p12")) | Set-Clipboard
# -> einfügen in IOS_CERTIFICATE_P12_BASE64

[Convert]::ToBase64String([IO.File]::ReadAllBytes("OnceAWeek_AdHoc.mobileprovision")) | Set-Clipboard
# -> einfügen in IOS_PROVISIONING_PROFILE_BASE64
```

**Linux / Git Bash:**
```bash
base64 -w 0 OnceAWeek.p12
echo ""
base64 -w 0 OnceAWeek_AdHoc.mobileprovision
```

---

### Schritt 7: GitHub Secrets eintragen
Öffne dein GitHub-Repository → **Settings → Secrets and variables → Actions → New repository secret**:

| Secret-Name | Wert |
| --- | --- |
| `IOS_CERTIFICATE_P12_BASE64` | Base64-Text von `OnceAWeek.p12` |
| `IOS_CERTIFICATE_PASSWORD` | Das Passwort von `OnceAWeek.p12` |
| `IOS_PROVISIONING_PROFILE_BASE64` | Base64-Text von `OnceAWeek_AdHoc.mobileprovision` |
| `IOS_TEAM_ID` | *(optional)* Deine 10-stellige Apple Team-ID |
| `IOS_BUNDLE_ID` | *(optional – wird sonst automatisch aus dem Profil gelesen!)* |

---

### Schritt 8: Signierte IPA auf GitHub bauen
1. Öffne im Repo den Reiter **Actions**.
2. Wähle links **„Build iOS IPA (Signiert für InstallOnAir)“**.
3. Klicke **Run workflow**:
   - **bundle_id:** leer lassen (wird automatisch aus deinem `.mobileprovision`-Profil gelesen!).
   - **marketing_version:** `1.0`
   - **build_number:** leer lassen (erhöht sich bei jedem Build automatisch, damit Updates auf dem iPhone sauber drüberinstalliert werden).
   - **check_udid:** *(empfohlen!)* Füge die UDID deines iPhones ein – der Workflow prüft dann direkt, ob genau dein iPhone freigeschaltet ist.
4. Warte ca. 2–4 Minuten.
5. Öffne den fertigen Workflow-Lauf → **Summary**: Dort siehst du alle geprüften Werte (Zertifikat, Ablaufdatum, `codesign`-Status und die Liste aller freigeschalteten UDIDs).
6. Lade unten unter **Artifacts** die Datei **`OnceAWeek-iOS-InstallOnAir-IPA`** herunter und entpacke die darin enthaltene **`OnceAWeek.ipa`**.

---

### Schritt 9: Auf InstallOnAir hochladen & auf dem iPhone installieren
1. Öffne [https://www.installonair.com/](https://www.installonair.com/) im Browser.
2. Ziehe die entpackte **`OnceAWeek.ipa`** in das Upload-Feld und warte, bis der Link fertig ist.
3. Öffne den generierten **Install-Link direkt in SAFARI auf dem iPhone** *(nicht im WhatsApp-, Mail- oder Telegram-Browser!)*.
4. Tippe auf **Install App** → bestätige **„Installieren“**.
5. Falls iOS danach beim Starten nach dem **Entwicklermodus** fragt (iOS 16/17/18+):
   - **Einstellungen → Datenschutz & Sicherheit → Entwicklermodus → Einschalten → iPhone neu starten → Bestätigen.**

### Schritt 10 (Alternative): Direkt auf einem Mac signieren & exportieren
Wenn du einen Mac mit Xcode hast, geht es noch schneller mit unserem Skript:
```bash
cd ios/OnceAWeek
chmod +x sign_and_export_ipa.sh verify_ipa.sh

# Option A: Automatisches Xcode-Signing (Account in Xcode angemeldet)
./sign_and_export_ipa.sh --team-id DEINE_TEAM_ID --bundle-id de.deinname.onceaweek --check-udid DEINE_UDID

# Option B: Mit .p12 + .mobileprovision
./sign_and_export_ipa.sh --p12 OnceAWeek.p12 --p12-pass "PASSWORT" --profile OnceAWeek_AdHoc.mobileprovision --check-udid DEINE_UDID
```
Die fertige, geprüfte `ios/OnceAWeek/OnceAWeek.ipa` kannst du direkt auf **installonair.com** hochladen.

---

# Weg 2: Kostenlos OHNE Apple Developer Account (0 €)

Wenn du **keinen** 99-$/Jahr-Apple-Developer-Account hast, verwende **nicht InstallOnAir**, sondern die kostenlose IPA aus dem Workflow **„Build iOS IPA (Unsigned – AltStore / SideStore / Sideloadly)“**:

1. Starte auf GitHub unter **Actions → „Build iOS IPA (Unsigned – AltStore / SideStore / Sideloadly)“ → Run workflow**.
2. Lade **`OnceAWeek-iOS-IPA`** herunter und entpacke **`OnceAWeek.ipa`**.
3. Wähle **eine** der drei kostenlosen Installationsmethoden (alle signieren automatisch mit deiner normalen Apple-ID):
   - **Sideloadly (Windows oder Mac, am schnellsten):**
     1. [sideloadly.io](https://sideloadly.io/) installieren.
     2. iPhone per Kabel verbinden & vertrauen.
     3. `OnceAWeek.ipa` hineinziehen, Apple-ID eingeben, **Start** drücken.
   - **SideStore / AltStore (danach kabellos alle 7 Tage erneuerbar):**
     1. SideStore oder AltStore einmalig einrichten.
     2. `OnceAWeek.ipa` auf das iPhone senden → mit SideStore/AltStore öffnen → installiert & signiert automatisch.
   - **Xcode (Mac):**
     ```bash
     cd ios/OnceAWeek
     chmod +x setup_ios.sh
     ./setup_ios.sh
     ```
     In Xcode unter **Signing & Capabilities** dein kostenloses Apple-Konto wählen → iPhone anschließen → **▶ Run**.
4. Danach auf dem iPhone einmalig vertrauen:
   - **Einstellungen → Allgemein → VPN & Geräteverwaltung → deine Apple-ID → „Vertrauen“**.
   - **Einstellungen → Datenschutz & Sicherheit → Entwicklermodus → Ein → Neustart**.

> **Hinweis zu kostenlosen Apple-IDs:** Apps laufen 7 Tage ab und werden per AltStore/SideStore/Sideloadly einfach wieder aufgefrischt (alle Daten & Fotos bleiben dabei erhalten!).

---

# Fehlerbehebung (Diagnose)

Prüfe jede `.ipa` jederzeit zuerst mit unserem Skript:
```bash
cd ios/OnceAWeek
chmod +x verify_ipa.sh
./verify_ipa.sh OnceAWeek.ipa DEINE_IPHONE_UDID
```

| Symptom / Meldung | Ursache | Lösung |
| --- | --- | --- |
| **„Integrität konnte nicht verifiziert werden“** | Unsignierte IPA hochgeladen | Weg 1 (signierter Workflow) oder Weg 2 (Sideloadly/AltStore) verwenden |
| **„Integrität konnte nicht verifiziert werden“** *(trotz Signatur)* | UDID dieses iPhones fehlt im Ad-Hoc-Profil | UDID unter *Devices* hinzufügen → Profil bearbeiten → neu herunterladen → Secret `IOS_PROVISIONING_PROFILE_BASE64` aktualisieren → Workflow neu starten |
| **Workflow meldet „App Store Profil“** | Falschen Profiltyp erstellt | Neues Profil unter *Distribution → **Ad Hoc*** erstellen |
| **Workflow meldet „.p12 passt nicht zum Profil“** | Development- statt Distribution-Zertifikat, oder falsches Zertifikat ausgewählt | Beim Bearbeiten des Ad-Hoc-Profils genau dasselbe Distribution-Zertifikat auswählen, aus dem die `.p12` exportiert wurde |
| **InstallOnAir lädt nicht / hängt bei „Warten…“** | Link in WhatsApp/Mail-In-App-Browser geöffnet oder Safari-Blockade | Link kopieren und **direkt in Safari** öffnen; altes halb-installiertes App-Icon vorher löschen |
| **„Entwicklermodus erforderlich“** | iOS 16+ Sicherheitsfunktion | *Einstellungen → Datenschutz & Sicherheit → Entwicklermodus → Ein → Neustart* |
| **Nach 1 Jahr plötzlich nicht mehr startbar** | Ad-Hoc-Profil/Zertifikat abgelaufen | Neues Zertifikat/Profil im Developer Portal erstellen, Secrets aktualisieren, neu bauen & drüberinstallieren (Daten bleiben erhalten!) |
| **Freund bekommt neues iPhone** | Neue UDID noch nicht im Profil | Neue UDID im Developer Portal registrieren → Ad-Hoc-Profil neu speichern & Base64-Secret aktualisieren → Workflow erneut starten |
