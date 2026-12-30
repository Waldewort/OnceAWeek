# OnceAWeek – iOS & iPadOS installieren

Vollständige SwiftUI-Partnerversion von **OnceAWeek** für **iPhone & iPad (iOS 17+)**. Android- und iOS-Geräte sprechen exakt dasselbe verschlüsselte Peer-to-Peer-Protokoll – ohne zentralen Server.

> **Wichtiger Hinweis zu InstallOnAir („Integrität konnte nicht verifiziert werden“):**
> Eine **unsignierte `.ipa`** kann auf iOS **niemals** über InstallOnAir installiert werden – dafür ist zwingend eine gültige Apple-Signatur mit Ad-Hoc-Provisioning-Profil (inkl. iPhone-UDID) nötig.

---

## Welcher Weg ist der richtige?

### Option A: **InstallOnAir (OTA-Link im Browser)** – mit Apple Developer Account (99 $/Jahr)
1. Folge der vollständigen Schritt-für-Schritt-Anleitung in **[`INSTALLONAIR_ANLEITUNG.md`](./INSTALLONAIR_ANLEITUNG.md)**.
2. Starte auf GitHub den Workflow **Actions → „Build iOS IPA (Signiert für InstallOnAir)“ → Run workflow**.
3. Lade das Artefakt **`OnceAWeek-iOS-InstallOnAir-IPA`** (`OnceAWeek.ipa`) herunter und lade es auf [installonair.com](https://www.installonair.com/) hoch.
4. Öffne den Link auf dem iPhone **direkt in Safari** und installiere die App.

*(Mit einem Mac kannst du alternativ `cd ios/OnceAWeek && ./sign_and_export_ipa.sh --team-id DEINE_TEAM_ID` nutzen.)*

### Option B: **Ohne bezahlten Apple Developer Account (0 €)** – AltStore / SideStore / Sideloadly
1. Öffne auf GitHub **Actions → „Build iOS IPA (Unsigned – AltStore / SideStore / Sideloadly)“ → Run workflow**.
2. Lade **`OnceAWeek-iOS-IPA`** (`OnceAWeek.ipa`) herunter.
3. Installiere sie mit **Sideloadly** (Windows/Mac), **SideStore** oder **AltStore** – dabei wird sie automatisch mit deiner kostenlosen Apple-ID signiert.

### Option C: Direkt über Xcode (Mac)
```bash
cd ios/OnceAWeek
chmod +x setup_ios.sh
./setup_ios.sh
```
In Xcode unter **Signing & Capabilities** dein Apple-Konto (auch kostenlos!) auswählen → iPhone anschließen → **Run (▶)**.

---

## IPA prüfen (Fehlerdiagnose)
Prüfe jede `.ipa` vor dem Hochladen auf InstallOnAir mit:
```bash
cd ios/OnceAWeek
chmod +x verify_ipa.sh
./verify_ipa.sh OnceAWeek.ipa DEINE_IPHONE_UDID
```

---

## Gemeinsamer 1-Minuten-Takt & Hintergrundbetrieb
- **Hintergrundbetrieb ist immer aktiv** (kein Schalter nötig).
- **Synchroner Uhrzeit-Takt:** Android- und iOS-Geräte peilen automatisch jede volle Minute bei **`:00` Sekunden** an (UTC-ausgerichtet, 25 Sekunden aktives Austauschfenster).
- **Protokoll & Kompatibilität:** Identische Verschlüsselung (`RSA-2048 OAEP-SHA256`, `HMAC-SHA256`, `AES-256-GCM`), identische Einladungslinks & QR-Codes (`onceaweek://join?code=OAW1-...`), Bonjour/mDNS (`_onceaweek._tcp`) und abwärtskompatibler Datenaustausch zwischen Android und iOS (`/api/v1/health`, Protokollversion 3).
- **Hinweis:** Im tiefen Energiesparmodus drosseln iOS (`BGAppRefreshTask`) und Android Doze lautloses Aufwachen im Hintergrund zeitweise; sobald die App geöffnet oder kurz geweckt wird, synchronisiert sie sofort zur nächsten vollen Minute.
