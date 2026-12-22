# Chroma Icons

Recolour a launchable Android activity’s icon and pin a **separate shortcut** to your existing home screen. Kotlin, Compose, Android 8.0+ (API 26), targeting API 36. No launcher replacement, network permission, account, analytics or root.

## Install and use

1. Open [Releases](https://github.com/stankhodak/Chroma-Icons/releases). When published, download the signed `Chroma-Icons-v0.2.0.apk` and compare its SHA-256 with the accompanying checksum. If there is no release yet, wait for a signed build.
2. Open the APK on your phone. If needed, allow installation from that browser or file manager temporarily, then revoke the permission. Respect device security policies.
3. Search for an app and select the desired launcher entry. Adjust hue, saturation and brightness, or choose Tint. For icons with separate layers, pick **Logo** or **Background** to colour one and keep the other. One-piece icons, and layered icons whose logo cannot be separated, become dark to pale shades of your colour. Use RGB sliders or six hex digits, then save a custom swatch. Select a saved swatch to delete it. Reset restores original colours.
4. Edit the label, tap **Add to home screen**, then confirm or drag as your launcher asks. Each request uses a new ID. Cancelling may produce no callback. A toast reports launcher confirmation only when received. Check placement yourself.
5. To hide the old home icon, long-press it on the home screen and choose **Remove** or **Remove from Home**. Avoid **Uninstall**. Your app drawer stays unchanged.

## Behaviour and privacy

Android distinguishes the publisher activity from the [shortcut intent](https://developer.android.com/reference/android/content/pm/ShortcutInfo.Builder#setIntent(android.content.Intent)). The latter can point outside the publisher. Chroma uses a private, no-display activity to recheck the exact exported MAIN/LAUNCHER component before opening it and to handle missing targets. It finishes immediately. Keep both apps installed. Disabled or removed targets cannot open.

[Pinning](https://developer.android.com/reference/android/content/pm/ShortcutManager#requestPinShortcut(android.content.pm.ShortcutInfo,%20android.content.IntentSender)) requires launcher support. The launcher controls placement, confirmation, duplicate handling, shortcut badges, size and masking. Notification dots and counts may differ or be absent. Adjust edits the whole icon. Tint can edit one adaptive layer. The layers are then combined and passed as an adaptive bitmap. The preview uses Android’s mask. OEM launchers and themed icons can differ.

Custom colours and the latest draft per activity (including label) stay in private preferences. Select the app again to recreate that design. Earlier variants are not a history. Clearing data discards drafts. Pinned labels and images are shared with Android and your launcher. Discovery uses only the current profile’s visible launcher activities.

## Actions and signing

[Validate](../../actions/workflows/ci.yml) runs on main pushes, pull requests and manual dispatch. It uses JDK 17 and the checked-in Gradle wrapper, runs lint and JVM colour tests, builds debug and test packages and exercises two fixture entries on an API 34 emulator. Check uploaded failure reports for details. Pinning depends on launcher support.

Before the first release, on a trusted private machine with Bash, a JDK, OpenSSL and an authenticated GitHub CLI with repository secret access, **once** run:

```bash
(
set -euo pipefail
umask 077
mkdir ~/chroma-signing
cd ~/chroma-signing
openssl rand -hex 32 > password
keytool -genkeypair -storetype PKCS12 -keystore chroma.p12 -alias chroma -keyalg RSA -keysize 4096 -validity 15000 -dname 'CN=Chroma Icons' -storepass:file password -keypass:file password
base64 < chroma.p12 | gh secret set CHROMA_KEYSTORE -R stankhodak/Chroma-Icons
gh secret set CHROMA_PASSWORD -R stankhodak/Chroma-Icons < password
)
```

### Windows alternative

Use this **instead of** the Bash commands. It needs only a JDK and a browser.

1. Install Java in PowerShell, then close and reopen PowerShell.

```powershell
winget install EclipseAdoptium.Temurin.17.JDK
```

2. Create the key and password. This stops if the folder already exists.

```powershell
& {
  $ErrorActionPreference = 'Stop'
  Get-Command keytool | Out-Null
  $folder = Join-Path $HOME 'chroma-signing'
  if (Test-Path $folder) { throw 'The chroma-signing folder already exists. Stop here so you do not replace your key.' }
  New-Item -ItemType Directory -Path $folder | Out-Null
  $bytes = New-Object byte[] 32
  $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($bytes)
  $rng.Dispose()
  [IO.File]::WriteAllText("$folder\password", [Convert]::ToBase64String($bytes))
  keytool -genkeypair -storetype PKCS12 -keystore "$folder\chroma.p12" -alias chroma -keyalg RSA -keysize 4096 -validity 15000 -dname "CN=Chroma Icons" -storepass:file "$folder\password" -keypass:file "$folder\password"
  if ($LASTEXITCODE -ne 0) { throw 'Key creation failed' }
  Write-Host 'Done. Your key is in' $folder
}
```

3. Copy the key, open [New secret](../../settings/secrets/actions/new), name it `CHROMA_KEYSTORE`, paste into Secret and save.

```powershell
Set-Clipboard -Value ([Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\chroma-signing\chroma.p12")))
```

4. Copy the password and save it the same way as `CHROMA_PASSWORD`. Paste both values into GitHub only, then clear your clipboard and its history.

```powershell
Set-Clipboard -Value ([IO.File]::ReadAllText("$HOME\chroma-signing\password"))
```

### Recovery and releases

Keep the directory private on encrypted storage and copy both files to an encrypted offline drive. Base64 is not encryption. To recover, restore the directory, enter it and repeat only the two upload steps. Never regenerate the key for updates. GitHub secrets cannot be retrieved as backups. Restrict changes to main, tags and workflows to trusted maintainers.

For each update increment versionCode and versionName in app/build.gradle.kts. After merging to main, dispatch [Release](../../actions/workflows/release.yml) from main with the matching tag (e.g. `v0.2.0`) or push that tag on a main commit. It reuses validation, assembles release, signs on a separate runner, checks the signature, alignment, package, SDK levels, version and debuggable flag, then verifies the digest again before publishing the APK and checksum. Only publication has contents write access.

## Test status and Samsung checklist

[Validate](../../actions/workflows/ci.yml) covers compilation, debug lint, JVM tests and an Android 14 (API 34) emulator. Icon tests cover tinting the logo, the background and one-piece icons. The editor test covers disabled and missing targets, search, editing, recreation, reset, saved colours, pinning and opening the selected alias. Launcher3 can place a shortcut on another page. No Samsung device test has been performed.

- On the S24 Ultra with Android 17 and One UI Home, try a legacy and an adaptive icon with themed icons on and off.
- Rotate, switch light/dark mode, reopen the editor and verify the saved colour and label.
- Cancel once, then confirm twice. Inspect placement, badge, edge quality, duplicates and notification dots.
- Launch the exact target and check Back and Recents. Disable a disposable target and retry.
- Remove only the new shortcut and verify the original app still opens from the drawer.
