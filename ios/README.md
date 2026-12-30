# OnceAWeek – iOS & iPadOS einfach installieren

Vollständige SwiftUI-Partnerversion von **OnceAWeek** für **iPhone & iPad (iOS 17+)**. Android- und iOS-Geräte sprechen exakt dasselbe verschlüsselte Peer-to-Peer-Protokoll – ohne zentralen Server.

> **Hinweis:** Diese Android-Umgebung erstellt nur die APK/AAB direkt. Für die iOS-App (`.ipa`) stehen dir zwei sehr einfache Wege bereit:

---

## Option A: Ohne Mac (am einfachsten – fertige `.ipa` über GitHub Actions)
1. Lade dieses Projekt zu GitHub hoch (z. B. über den GitHub-Export).
2. Öffne auf GitHub den Reiter **Actions → „Build iOS IPA (Unsigned)“ → Run workflow**.
3. Nach wenigen Minuten lädst du das fertige Paket **`OnceAWeek-iOS-IPA`** (`OnceAWeek.ipa`) herunter.
4. Installiere `OnceAWeek.ipa` direkt auf deinem iPhone oder iPad mit **AltStore**, **SideStore** oder **Sideloadly**.

## Option B: Mit einem Mac (ein einziger Befehl)
1. Repo/ZIP entpacken und im Terminal ausführen:
   ```bash
   cd ios/OnceAWeek
   chmod +x setup_ios.sh
   ./setup_ios.sh
   ```
2. In Xcode unter **Signing & Capabilities** dein Apple-Konto (auch kostenlos!) auswählen.
3. iPhone/iPad anschließen und auf **Run (▶)** drücken – fertig!

---

## Gemeinsamer 1-Minuten-Takt & Hintergrundbetrieb
- **Hintergrundbetrieb ist immer aktiv** (kein Schalter nötig).
- **Synchroner Uhrzeit-Takt:** Android- und iOS-Geräte peilen automatisch jede volle Minute bei **`:00` Sekunden** an (UTC-ausgerichtet, 25 Sekunden aktives Austauschfenster).
- **Protokoll & Kompatibilität:** Identische Verschlüsselung (`RSA-2048 OAEP-SHA256`, `HMAC-SHA256`, `AES-256-GCM`), identische Einladungslinks & QR-Codes (`onceaweek://join?code=OAW1-...`), Bonjour/mDNS (`_onceaweek._tcp`) und abwärtskompatibler Datenaustausch zwischen Android und iOS (`/api/v1/health`, Protokollversion 3).
- **Ehrlicher Hinweis:** Im tiefen Energiesparmodus drosseln iOS (`BGAppRefreshTask`) und Android Doze lautloses Aufwachen im Hintergrund zeitweise; sobald die App geöffnet oder kurz geweckt wird, synchronisiert sie sofort zur nächsten vollen Minute.
