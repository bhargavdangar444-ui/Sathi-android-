# Offline Harmonium

A standalone Android harmonium app prototype, separate from SAATHI. It runs locally and does not require an AI server, API token, account, or internet connection.

## Sound modes
- 1 reed
- 2 reeds (slightly detuned blend)
- 3 reeds (fuller blend)

The current prototype synthesizes a reed-like tone from harmonics. It is not yet a sampled recording of a Palitana-made harmonium. Authentic instrument-specific sound requires legally obtained recordings of each reed and note.

## Build
Run `gradle assembleDebug` from this directory with Android SDK installed. GitHub Actions workflow builds the debug APK.
