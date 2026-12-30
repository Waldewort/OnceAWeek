#!/usr/bin/env bash
set -euo pipefail

# Baut und signiert OnceAWeek.ipa lokal auf einem Mac für InstallOnAir (Ad Hoc).
#
# Nutzung mit automatischem Xcode-Signing (empfohlen auf dem eigenen Mac):
#   ./sign_and_export_ipa.sh --team-id DEINE10STELLIGETEAMID --bundle-id com.deinname.onceaweek
#
# Nutzung mit expliziter .p12 + .mobileprovision:
#   ./sign_and_export_ipa.sh --p12 cert.p12 --p12-pass "geheim" --profile OnceAWeek_AdHoc.mobileprovision

cd "$(dirname "$0")"

TEAM_ID=""
BUNDLE_ID="com.aistudio.onceaweek.mpxkqz"
MARKETING_VER="1.0"
BUILD_NUM="1"
P12_PATH=""
P12_PASS=""
PROFILE_PATH=""
CHECK_UDID=""

while [ $# -gt 0 ]; do
  case "$1" in
    --team-id) TEAM_ID="$2"; shift 2 ;;
    --bundle-id) BUNDLE_ID="$2"; shift 2 ;;
    --version) MARKETING_VER="$2"; shift 2 ;;
    --build) BUILD_NUM="$2"; shift 2 ;;
    --p12) P12_PATH="$2"; shift 2 ;;
    --p12-pass) P12_PASS="$2"; shift 2 ;;
    --profile) PROFILE_PATH="$2"; shift 2 ;;
    --check-udid) CHECK_UDID="$2"; shift 2 ;;
    -h|--help)
      echo "Nutzung:"
      echo "  Automatisch: $0 --team-id TEAMID [--bundle-id ID] [--version 1.0] [--build 1] [--check-udid UDID]"
      echo "  Manuell:     $0 --p12 datei.p12 --p12-pass PASSWORT --profile profil.mobileprovision [--bundle-id ID] [--check-udid UDID]"
      exit 0
      ;;
    *) echo "Unbekannte Option: $1"; exit 1 ;;
  esac
done

if ! command -v xcodegen >/dev/null 2>&1; then
  echo "Installiere XcodeGen..."
  brew install xcodegen
fi

echo "1/4 Generiere Xcode-Projekt..."
xcodegen generate

TMP_DIR="$(mktemp -d)"
KEYCHAIN_PATH=""
INSTALLED_PROFILE=""
cleanup() {
  if [ -n "$KEYCHAIN_PATH" ]; then
    security delete-keychain "$KEYCHAIN_PATH" 2>/dev/null || true
  fi
  if [ -n "$INSTALLED_PROFILE" ]; then
    rm -f "$INSTALLED_PROFILE" 2>/dev/null || true
  fi
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

EXPORT_PLIST="$TMP_DIR/ExportOptions.plist"
rm -rf build/OnceAWeek.xcarchive build/export OnceAWeek.ipa

if [ -n "$P12_PATH" ] || [ -n "$PROFILE_PATH" ]; then
  if [ -z "$P12_PATH" ] || [ -z "$PROFILE_PATH" ]; then
    echo "❌ Bitte sowohl --p12 als auch --profile angeben!"
    exit 1
  fi

  DECODED_PLIST="$TMP_DIR/profile.plist"
  security cms -D -i "$PROFILE_PATH" > "$DECODED_PLIST"

  PROFILE_UUID=$(/usr/libexec/PlistBuddy -c "Print :UUID" "$DECODED_PLIST")
  PROFILE_TEAM=$(/usr/libexec/PlistBuddy -c "Print :TeamIdentifier:0" "$DECODED_PLIST")
  APP_ID_FULL=$(/usr/libexec/PlistBuddy -c "Print :Entitlements:application-identifier" "$DECODED_PLIST")
  GET_TASK_ALLOW=$(/usr/libexec/PlistBuddy -c "Print :Entitlements:get-task-allow" "$DECODED_PLIST" 2>/dev/null || echo "false")
  PROVISIONS_ALL=$(/usr/libexec/PlistBuddy -c "Print :ProvisionsAllDevices" "$DECODED_PLIST" 2>/dev/null || echo "false")

  TEAM_ID="${TEAM_ID:-$PROFILE_TEAM}"
  EXTRACTED_BUNDLE="${APP_ID_FULL#${PROFILE_TEAM}.}"
  if [ "$EXTRACTED_BUNDLE" != "*" ]; then
    BUNDLE_ID="$EXTRACTED_BUNDLE"
  fi

  if [ "$PROVISIONS_ALL" = "true" ]; then
    METHOD="enterprise"
  elif [ "$GET_TASK_ALLOW" = "true" ]; then
    METHOD="debugging"
  else
    METHOD="release-testing"
  fi

  KEYCHAIN_PATH="$TMP_DIR/oaw.keychain-db"
  KEYCHAIN_PASS="$(uuidgen)"
  security create-keychain -p "$KEYCHAIN_PASS" "$KEYCHAIN_PATH"
  security set-keychain-settings -lut 21600 "$KEYCHAIN_PATH"
  security unlock-keychain -p "$KEYCHAIN_PASS" "$KEYCHAIN_PATH"
  security import "$P12_PATH" -P "$P12_PASS" -A -t cert -f pkcs12 -k "$KEYCHAIN_PATH"
  security set-key-partition-list -S apple-tool:,apple:,codesign: -s -k "$KEYCHAIN_PASS" "$KEYCHAIN_PATH"
  security list-keychains -d user -s "$KEYCHAIN_PATH" login.keychain-db

  SIGNING_HASH=$(security find-identity -v -p codesigning "$KEYCHAIN_PATH" | head -n 1 | awk '{print $2}')
  if [ -z "$SIGNING_HASH" ]; then
    echo "❌ Kein gültiges Signing-Zertifikat in $P12_PATH gefunden!"
    exit 1
  fi

  mkdir -p "$HOME/Library/MobileDevice/Provisioning Profiles"
  INSTALLED_PROFILE="$HOME/Library/MobileDevice/Provisioning Profiles/${PROFILE_UUID}.mobileprovision"
  cp "$PROFILE_PATH" "$INSTALLED_PROFILE"

  cat > "$EXPORT_PLIST" <<EOF
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>method</key><string>${METHOD}</string>
  <key>teamID</key><string>${TEAM_ID}</string>
  <key>signingStyle</key><string>manual</string>
  <key>signingCertificate</key><string>${SIGNING_HASH}</string>
  <key>provisioningProfiles</key>
  <dict><key>${BUNDLE_ID}</key><string>${PROFILE_UUID}</string></dict>
  <key>compileBitcode</key><false/>
  <key>stripSwiftSymbols</key><true/>
  <key>destination</key><string>export</string>
  <key>thinning</key><string>&lt;none&gt;</string>
</dict>
</plist>
EOF

  echo "2/4 Erstelle signiertes Archiv ($BUNDLE_ID)..."
  xcodebuild archive \
    -project OnceAWeek.xcodeproj \
    -scheme OnceAWeek \
    -configuration Release \
    -destination 'generic/platform=iOS' \
    -archivePath build/OnceAWeek.xcarchive \
    PRODUCT_BUNDLE_IDENTIFIER="$BUNDLE_ID" \
    MARKETING_VERSION="$MARKETING_VER" \
    CURRENT_PROJECT_VERSION="$BUILD_NUM" \
    DEVELOPMENT_TEAM="$TEAM_ID" \
    CODE_SIGN_STYLE=Manual \
    CODE_SIGN_IDENTITY="$SIGNING_HASH" \
    PROVISIONING_PROFILE_SPECIFIER="$PROFILE_UUID" \
    OTHER_CODE_SIGN_FLAGS="--keychain $KEYCHAIN_PATH"
else
  if [ -z "$TEAM_ID" ]; then
    echo "❌ Bitte --team-id DEINE_TEAM_ID angeben (oder --p12 + --profile für manuelles Signing)."
    exit 1
  fi
  METHOD="release-testing"
  cat > "$EXPORT_PLIST" <<EOF
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>method</key><string>${METHOD}</string>
  <key>teamID</key><string>${TEAM_ID}</string>
  <key>signingStyle</key><string>automatic</string>
  <key>compileBitcode</key><false/>
  <key>stripSwiftSymbols</key><true/>
  <key>destination</key><string>export</string>
  <key>thinning</key><string>&lt;none&gt;</string>
</dict>
</plist>
EOF

  echo "2/4 Erstelle automatisch signiertes Archiv ($BUNDLE_ID)..."
  xcodebuild archive \
    -project OnceAWeek.xcodeproj \
    -scheme OnceAWeek \
    -configuration Release \
    -destination 'generic/platform=iOS' \
    -archivePath build/OnceAWeek.xcarchive \
    -allowProvisioningUpdates \
    PRODUCT_BUNDLE_IDENTIFIER="$BUNDLE_ID" \
    MARKETING_VERSION="$MARKETING_VER" \
    CURRENT_PROJECT_VERSION="$BUILD_NUM" \
    DEVELOPMENT_TEAM="$TEAM_ID" \
    CODE_SIGN_STYLE=Automatic
fi

echo "3/4 Exportiere OnceAWeek.ipa..."
if ! xcodebuild -exportArchive \
  -archivePath build/OnceAWeek.xcarchive \
  -exportPath build/export \
  -exportOptionsPlist "$EXPORT_PLIST" \
  -allowProvisioningUpdates; then
  if [ "$METHOD" = "release-testing" ]; then
    sed -i '' 's/<string>release-testing<\/string>/<string>ad-hoc<\/string>/' "$EXPORT_PLIST"
    xcodebuild -exportArchive \
      -archivePath build/OnceAWeek.xcarchive \
      -exportPath build/export \
      -exportOptionsPlist "$EXPORT_PLIST" \
      -allowProvisioningUpdates
  else
    exit 1
  fi
fi

mv build/export/OnceAWeek.ipa OnceAWeek.ipa

echo "4/4 Prüfe erzeugte IPA..."
chmod +x verify_ipa.sh
if [ -n "$CHECK_UDID" ]; then
  ./verify_ipa.sh OnceAWeek.ipa "$CHECK_UDID"
else
  ./verify_ipa.sh OnceAWeek.ipa
fi

echo ""
echo "✅ Fertig! Datei bereit für https://www.installonair.com/: $(pwd)/OnceAWeek.ipa"
