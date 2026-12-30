# Zesty Craft — com.zesty.craft

## Features
- Package: `com.zesty.craft`
- Logo: your Luffy / Zesty Craft art (mipmap + drawable)
- Core module blobs are present in `assets/lib/*.bin`; their current encoding has not been verified against the native decoder
- Native decode attempt via `libzesty_core.so` (decoder compatibility still needs verification)
- Splash with progressive load + guard token
- Map ID input, multi-ID list upload/save
- Background foreground service (CraftEngineService)
- Floating overlay: live **likes sent · matches played · joins · fails · runtime**
- Toggles: floating on/off, background run, auto-like
- Stats persisted across restarts (no fabricated activity)
- R8 minify + resource shrink on release

## Build
```bash
cd ZestyCraft
# set sdk.dir in local.properties
./gradlew assembleRelease
```
APK: `app/build/outputs/apk/release/app-release.apk`

## Structure
```
app/src/main/
  assets/lib/     <- encoded craftland core (zc_00.bin …)
  assets/anime/   <- anime images
  cpp/            <- native protect + decode
  java/com/zesty/craft/
    core/         <- NativeBridge, LibLoader, Stats, Session
    service/      <- Engine + Floating
    ui/           <- Splash + Main
```

## Security notes
- Cleartext network traffic is disabled by default.
- Passwords are not persisted by the app.
- XOR obfuscation and anti-debug checks do not provide strong secrecy; do not embed API secrets in the APK.
- The engine currently stays idle and does not claim simulated joins/likes are real.

## Protection
- Encoded assets are obfuscated at rest; this is not cryptographic protection
- Native XOR stream + inflate only in memory
- ProGuard / R8 full mode
- Basic anti-debug signal only (not a security boundary)
- extractNativeLibs + hidden symbols
