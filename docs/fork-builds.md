# Building your own APKs

A debug build is signed with a key Android Studio or Gradle makes on the
machine that builds it. GitHub's build machines are new every run, so each CI
build gets a different key, and Android refuses to install one over another
(the older app has to be uninstalled first, which also deletes X-Tools' unpacked
engine). A stable key fixes that.

## One-time setup

1. Make a key on any computer with Java (keep the file and passwords safe, and
   never commit them):

   ```bash
   keytool -genkeypair -v -keystore ci-signing.jks -alias modloader \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Turn the file into one line of text:

   ```bash
   base64 -w0 ci-signing.jks
   ```

   (On macOS use `base64 -i ci-signing.jks`.)

3. In the GitHub repository open **Settings, Secrets and variables, Actions**
   and add four repository secrets:

   | Secret | Value |
   | --- | --- |
   | `KEYSTORE_BASE64` | the one line from step 2 |
   | `KEYSTORE_PASSWORD` | the keystore password |
   | `KEY_ALIAS` | `modloader` (or the alias you used) |
   | `KEY_PASSWORD` | the key password |

4. Run the **CI** workflow (Actions tab, Run workflow, or push to `main`).

With the secrets present, Mod Loader Tools is signed with your key in both the
debug and release APKs, and CI also uploads a release APK. The release APK is
the one to install for everyday use: it has no debug overhead.

The first install of a build signed with your key still needs the official
Mod Loader Tools app uninstalled once, because the official release uses a
different key. After that, new builds update in place and keep the engine.

## Building locally

Put the same four values in `mod-loader-tools/keystore.properties`
(already ignored by git), with `storeFile` pointing at the key file relative to
`mod-loader-tools/`, then run `./gradlew :app:assembleDebug` or
`:app:assembleRelease` inside `mod-loader-tools`.
