# Release signing

HealthVault can produce a signed Android release APK when all four release-signing values are supplied. No keystore or password is stored in the repository.

## 1. Generate a release keystore

Run this command on your development machine with a JDK installed:

```bash
keytool -genkeypair -v \
  -storetype JKS \
  -keystore /secure/path/healthvault-release.jks \
  -alias healthvault \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Choose a strong password when prompted. Back up the keystore and its passwords in a password manager. Keep the keystore private and never commit it.

## 2. Provide the signing values

Set these environment variables in your shell:

```bash
export RELEASE_STORE_FILE=/secure/path/healthvault-release.jks
read -s -p "Keystore password: " RELEASE_STORE_PASSWORD; echo; export RELEASE_STORE_PASSWORD
export RELEASE_KEY_ALIAS=healthvault
read -s -p "Key password: " RELEASE_KEY_PASSWORD; echo; export RELEASE_KEY_PASSWORD
```

Alternatively, set the corresponding Gradle properties: `releaseStoreFile`, `releaseStorePassword`, `releaseKeyAlias`, and `releaseKeyPassword`. Keep any private Gradle properties file out of version control.

All four values are required. If only some are supplied, Gradle stops with an incomplete-configuration error. Without signing values, debug builds and unsigned release builds continue to work. The unsigned output is named `app-release-unsigned.apk`; a signed build produces `app-release.apk`.

## 3. Build and verify

```bash
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. Verify its signature with the Android SDK's `apksigner` tool:

```bash
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose app/build/outputs/apk/release/app-release.apk
```

For CI, store the keystore and passwords in your CI secret manager and never print them in logs. If you use Google Play App Signing, follow the Play Console instructions for uploading the release keystore and keep a secure backup.
