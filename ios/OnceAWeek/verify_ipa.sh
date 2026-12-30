#!/usr/bin/env bash
set -euo pipefail

# Prüft eine beliebige .ipa-Datei auf InstallOnAir-Tauglichkeit.
# Nutzung: ./verify_ipa.sh OnceAWeek.ipa [OPTIONAL_IPHONE_UDID]

if [ $# -lt 1 ]; then
  echo "Nutzung: $0 <pfad-zur.ipa> [optionale-iPhone-UDID]"
  exit 1
fi

IPA_PATH="$1"
CHECK_UDID="${2:-}"

if [ ! -f "$IPA_PATH" ]; then
  echo "❌ Datei nicht gefunden: $IPA_PATH"
  exit 1
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "🔍 Entpacke $IPA_PATH ..."
unzip -q "$IPA_PATH" -d "$TMP_DIR"

APP_DIR="$(find "$TMP_DIR/Payload" -maxdepth 1 -name '*.app' | head -n 1 || true)"
if [ -z "$APP_DIR" ]; then
  echo "❌ Ungültige IPA: Kein .app-Ordner in Payload/ gefunden."
  exit 1
fi
echo "📦 App gefunden: $(basename "$APP_DIR")"

# 1. Info.plist auslesen
if [ -f "$APP_DIR/Info.plist" ]; then
  /usr/bin/python3 - "$APP_DIR/Info.plist" <<'PY'
import plistlib, sys
with open(sys.argv[1], "rb") as f:
    info = plistlib.load(f)
print(f"   Name:      {info.get('CFBundleDisplayName') or info.get('CFBundleName')}")
print(f"   Bundle-ID: {info.get('CFBundleIdentifier')}")
print(f"   Version:   {info.get('CFBundleShortVersionString')} (Build {info.get('CFBundleVersion')})")
PY
fi

# 2. embedded.mobileprovision prüfen
PROFILE="$APP_DIR/embedded.mobileprovision"
if [ ! -f "$PROFILE" ]; then
  echo ""
  echo "❌ FEHLER: Keine embedded.mobileprovision in der IPA!"
  echo "   → Diese IPA ist UNSIGNIERT."
  echo "   → Auf InstallOnAir führt das IMMER zu: „Integrität konnte nicht verifiziert werden“."
  echo "   → Lösung:"
  echo "     • Mit Apple Developer Account: Workflow „Build iOS IPA (Signiert für InstallOnAir)“ nutzen."
  echo "     • Kostenlos ohne Developer Account: Sideloadly, SideStore oder AltStore statt InstallOnAir nutzen."
  exit 2
fi

# CMS-Signatur aus Provisioning-Profil entfernen (macOS: security cms, Linux: openssl cms)
DECODED_PLIST="$TMP_DIR/profile.plist"
if command -v security >/dev/null 2>&1; then
  security cms -D -i "$PROFILE" > "$DECODED_PLIST"
elif command -v openssl >/dev/null 2>&1; then
  openssl cms -inform DER -verify -noverify -in "$PROFILE" -out "$DECODED_PLIST" >/dev/null 2>&1 || \
    openssl smime -inform der -verify -noverify -in "$PROFILE" > "$DECODED_PLIST" 2>/dev/null
else
  echo "⚠️ Weder 'security' noch 'openssl' verfügbar – kann embedded.mobileprovision nicht entschlüsseln."
  exit 0
fi

/usr/bin/python3 - "$DECODED_PLIST" "$CHECK_UDID" <<'PY'
import plistlib, datetime, sys
plist_path = sys.argv[1]
check_udid = sys.argv[2].strip().lower()

with open(plist_path, "rb") as f:
    p = plistlib.load(f)

name = p.get("Name", "?")
team = (p.get("TeamIdentifier") or ["?"])[0]
ent = p.get("Entitlements", {})
app_id = ent.get("application-identifier", "?")
get_task = bool(ent.get("get-task-allow", False))
all_devices = bool(p.get("ProvisionsAllDevices", False))
devices = [str(d) for d in p.get("ProvisionedDevices", [])]
exp = p.get("ExpirationDate")
now = datetime.datetime.now(datetime.timezone.utc)
if exp and exp.tzinfo is None:
    exp = exp.replace(tzinfo=datetime.timezone.utc)

print("")
print("📜 Provisioning-Profil:")
print(f"   Name:           {name}")
print(f"   Team-ID:        {team}")
print(f"   App-Identifier: {app_id}")
print(f"   Gültig bis:     {exp}")

if exp and exp < now:
    print("   ❌ STATUS: PROFIL ABGELAUFEN! Erstelle ein neues Profil im Apple Developer Portal.")
    sys.exit(3)

if all_devices:
    print("   ✅ Typ: Enterprise (In-House) – gilt für alle Geräte.")
elif devices and not get_task:
    print(f"   ✅ Typ: Ad Hoc (InstallOnAir-geeignet!) – {len(devices)} Geräte freigeschaltet.")
elif devices and get_task:
    print(f"   ⚠️ Typ: Development (Debugging) – {len(devices)} Geräte freigeschaltet.")
    print("      (Funktioniert oft, besser ist ein echtes Ad-Hoc-Distribution-Profil.)")
else:
    print("   ❌ Typ: APP STORE PROFIL (KEINE UDIDs)!")
    print("      → Ein App-Store-Profil funktioniert NICHT über InstallOnAir!")
    print("      → Bitte im Apple Developer Portal ein Ad-Hoc-Profil anlegen.")
    sys.exit(4)

if devices:
    print("   Freigeschaltete UDIDs:")
    for d in devices:
        marker = "  <-- ✅ DEIN IPHONE" if (check_udid and d.lower() == check_udid) else ""
        print(f"     • {d}{marker}")

if check_udid and not all_devices:
    if any(d.lower() == check_udid for d in devices):
        print(f"\n✅ Deine UDID ({sys.argv[2]}) IST im Profil freigeschaltet.")
    else:
        print(f"\n❌ Deine UDID ({sys.argv[2]}) FEHLT im Profil!")
        print("   → Auf diesem iPhone wird iOS 'Integrität konnte nicht verifiziert werden' anzeigen.")
        sys.exit(5)
PY

# 3. Vollständige codesign-Prüfung (nur auf macOS verfügbar)
if command -v codesign >/dev/null 2>&1; then
  echo ""
  echo "🔐 Prüfe kryptografische App-Signatur (codesign)..."
  codesign --verify --deep --strict --verbose=2 "$APP_DIR"
  echo "✅ Signatur ist vollständig gültig!"
else
  echo ""
  echo "ℹ️ Hinweis: Vollständige 'codesign'-Prüfung ist nur auf macOS verfügbar."
fi

echo ""
echo "🎉 Prüfung abgeschlossen."
