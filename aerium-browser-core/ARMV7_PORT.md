# Aerium Browser Core — 32-bit Android (`armeabi-v7a`) Port

This is a direct source-level port and optimization of `aerium-browser/aerium-browser-core` (pinned to Chromium `160.0.8195.84`) targeting 32-bit Android ARMv7-A (`armeabi-v7a`) devices.

## Changes Made

1. **`args.gn`** — Switched `target_cpu = "arm"` and added verified Chromium `160.0.8195.84` `build/config/arm.gni` flags:
   - `arm_version = 7`
   - `arm_arch = "armv7-a"`
   - `arm_use_thumb = true` (Thumb-2 code density for smaller APK and better I-cache hit rate)
   - `chrome_pgo_phase = 2` (explicitly kept on because Chromium sets `is_high_end_android = false` for `arm`, which otherwise disables PGO; verified `build/config/compiler/pgo/BUILD.gn` selects `//chrome/build/android-arm32.pgo.txt`)
   - Left `arm_fpu`, `arm_use_neon`, and `arm_float_abi` unset because Chromium 160 hardcodes `neon` and `softfp` outside `declare_args()`.
   - Kept `is_official_build = true`, `is_debug = false`, `dcheck_always_on = false`, `symbol_level = 0`, ThinLTO, `-Os`, and MLGO `arm32-size` enabled automatically by Chromium for `target_cpu = "arm"`.
2. **`build.sh`** — Added `arm)` -> `AERIUM_ABI=armeabi-v7a`, defaulted `AERIUM_TARGET_CPU` to `arm`, stripped ARM32-only GN args when building `arm64`/`x64`, added RAM/CPU auto-tuning for non-CI `autoninja -j`, added `AERIUM_APK_SUFFIX`, and added `AERIUM_SKIP_DEBUG_ARCHIVE=1`.
3. **`lib.sh`** — Added `AERIUM_SIGNING_MODE=debug` (and automatic fallback when signing secrets are absent) to generate a standard Android debug keystore via `keytool`.
4. **`defaults/aerium_defaults.cc`** — Included `build/build_config.h` and gated `SitePerProcess` and `SpeculativeImageDecodes` behind `!defined(ARCH_CPU_32_BITS)` (or `memory > 3200 MiB` on 32-bit devices) to prevent OOM thrashing on 1–3 GB RAM phones while preserving 64-bit defaults.
5. **`patches/0053-Optimize-desktop-android-defaults-for-32-bit-ARM.patch`** — Verified with `git am -3` on Chromium `160.0.8195.84` `chrome/browser/chrome_browser_field_trials.cc` after patches `0037`, `0041`, and `0042`. Guards `kV8AndroidDesktopHighEndConfig`, `kSitePerProcess`, `kSiteIsolationEnableMemoryThresholdAndroid` disable, and `kLoadAllTabsAtStartup` with `#if !defined(ARCH_CPU_32_BITS)`.
6. **`.github/workflows/build-armv7a-release.yml`** — 16-stage auto-resuming workflow triggered on `push` to `main`/`master` and `workflow_dispatch`. Uses upstream `./.github/actions/stage` on free `ubuntu-24.04` runners (350 min per stage, two checkpointed slices per stage), signs with a generated debug keystore (no secrets required), publishes `*-armeabi-v7a-debug.apk` + `SHA256SUMS.txt` directly to GitHub Releases (`prerelease: true`), and automatically deletes all temporary Actions checkpoint artifacts immediately after publishing so no leftover artifacts remain.

## Known Limitations & What Could Not Be Verified Here

- **No full Chromium compilation or device execution here**: Full Chromium 160 source (~40+ GB) cannot be compiled or run on ARMv7-A hardware in this environment. Only GN args, PGO/arm config files, `chrome_browser_field_trials.cc` patch application (`git am -3`), shell syntax (`bash -n`), and YAML syntax were verified.
- **6-hour GitHub-hosted runner timeout without Actions Artifacts**: Because intermediate checkpoint artifacts are disabled per request, a cold Chromium build from scratch typically exceeds the 360-minute limit of a free `ubuntu-24.04` (4 vCPU / 16 GB RAM) job. Set the repository variable `AERIUM_ARMV7_RUNNER` to a larger or self-hosted runner (recommended: 16+ cores, 64+ GB RAM, 200+ GB disk) to finish in a single job with zero artifacts.
- **Android 10 (API 29) minimum**: Chromium `160.0.8195.84` sets `default_min_sdk_version = 29` in `build/config/android/config.gni`; older Android 5–9 32-bit devices are not supported.
- **Open-source core only**: Upstream `build.yml` depends on the private `aerium-browser/aerium-browser-ui` repo via `AERIUM_UI_KEY`. This workflow builds `aerium-core` (`ChromePublic.apk` package `com.aeriumbrowser.core`) without the private UI layer.
- **"Debug APK" means debug-signed optimized build**: Compiling Chromium with `is_debug = true` disables optimizations/PGO and produces a very slow, oversized APK that frequently OOMs on 32-bit devices. The workflow keeps `is_debug = false` / `is_official_build = true` and signs the APK with a generated Android debug keystore.
- **Upstream runtime caveats**: `is_desktop_android = true` combined with `target_cpu = "arm"` is allowed by `build/config/chrome_build.gni`, but upstream Chrome does not heavily test that combination, so compilation/link or runtime issues (e.g., extensions UI, 32-bit V8/memory limits, or ThinLTO link memory) can only be caught when GitHub runs `./build.sh`.
- **NEON required**: Chromium 160 hardcodes `-mfpu=neon` on Android ARMv7-A; non-NEON ARMv7 chips (e.g., early Tegra 2) cannot run it.
- **Ephemeral debug key**: Each workflow run generates a new debug keystore, so installing a newer release APK over an older one requires uninstalling first (unless you later configure fixed `LOCAL_TEST_JKS` / `STORE_TEST_JKS` secrets).
