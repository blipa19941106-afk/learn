# Priors

A native Android app for learning what the research actually shows about health, the mind, thinking, behaviour and social life. Every finding carries an evidence grade, an effect size in plain terms, what it does not show, and its sources. Not medical advice.

This branch (`v2`) is Priors. Evidence Ledger, the first version, is preserved on `v1` and `main`; the two apps install side by side.

## What is in it

- **Findings**: 135 entries in seven areas, graded A to D by strength of evidence, not by fame. Failed replications, shrunken effects and myths are kept, with what replaced them.
- **Paths**: 9 guided paths of 37 short lessons that build on the findings, each ending with a check question.
- **Principles**: 80 one-sentence takeaways, one a day on the Today screen and on the home-screen widget.
- **Practices**: 21 things worth doing, each with steps, the evidence behind it and a caution.
- **Concepts**: 29 method ideas (effect size, confounding, publication bias and so on), linked from lessons and findings.
- **Guess first**: 115 findings ask you to guess the size of an effect before showing it; the You tab tracks whether you tend to expect too much or too little.
- **Review**: spaced retrieval of 270 questions, with the schedule carried over from Evidence Ledger if you import its backup.

## How the content is built

- `data/*.json` hold the findings (short keys; see the top of `tools/build_content.py`).
- `content/` holds concepts, principles, practices and the paths (`content/paths/*.json`, one file per path).
- `python3 tools/build_content.py` validates everything (missing references, forest-plot intervals, prediction answers, no en or em dashes) and writes `app/src/main/assets/content.json` and the widget's `principles.json`.

Every claim and citation was checked against its source by web search before it went in; anything that could not be verified was left out.

## Building and installing

There is no local build. Every push to `v2` runs `.github/workflows/priors.yml`: it rebuilds the content, compiles a signed APK, then installs it on an emulator and stores screenshots of the main screens on the `ci-screenshots-v2` branch. A commit whose message contains `[release]` also publishes the APK as a GitHub release named `v2.0.N`.

To install: open the latest `v2.0.N` release on the Releases page, download `priors.apk`, and allow installation from your browser when Android asks.

The signing key (`app/ledger.keystore`) is committed on purpose so that each build updates the previous one. Anyone with the repository can sign an APK that installs over yours, so keep the repository private or move the key into a secret.
