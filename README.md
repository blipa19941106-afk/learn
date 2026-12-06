# Evidence Ledger

A reference and study app on findings about health, the mind, thinking, behaviour and social life, each with an evidence grade, an effect size in plain terms and its limits. Not medical advice.

- `data/*.json` are the entries. `python3 build.py` validates them and writes `web/data.js`.
- `web/` is the whole app (HTML, CSS, JavaScript, fonts). It runs from a file with no network.
- `android/` wraps `web/` in a WebView. Every push to `main` builds a signed APK with GitHub Actions and attaches it to a release.

Install on the phone from the latest release: open the Releases page, download `evidence-ledger.apk`, allow installation from the browser when asked.

The signing key in `android/app/ledger.keystore` is committed on purpose so that each build updates the previous one. Keep the repository private, or replace the key with a secret, if that matters to you.
