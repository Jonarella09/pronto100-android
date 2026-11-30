# License and provenance

## What was ported

The native conversion engine comes from Magicard's official Linux CUPS driver 1.5.0. Its raster filter, native color conversion and RP2 encoder were adapted to compile with Android's NDK. A small new CUPS-compatible shim supplies the fixed CR80 raster and PPD options; JNI, PDF rendering, Android PrintService discovery and USB transport are new integration code.

The Mac installation was used as an executable conversion reference and to inspect print defaults; [DEVELOPMENT.md](DEVELOPMENT.md) describes the actual comparison method and its limits. Mac or Windows binaries, firmware, SDK tools and private signing keys are not redistributed in this source package. Calling this a port of the Linux user-space raster driver is accurate; calling it an official Magicard Android driver would not be.

## Audit basis

The official archive and SHA-256 are recorded in [UPSTREAM.txt](../UPSTREAM.txt). The embedded license notice in upstream src/rastertoultra.c explicitly permits GPL version 2 or later; src/cmdtoultra.c carries the same grant. The supporting files were supplied with that GPL program. Some supporting files, color tables and the PPD do not contain individual license grants. No contradictory proprietary restriction was found in the included files; this project treats them as supporting material of the distributed GPL program, rather than inventing independent per-file grants.

The Pronto 100 PPD is copied unchanged. The complete upstream source directory is retained except the unused precompiled query executable. Only three vendor files are modified; each has a prominent dated notice. No vendor notice was removed. The provenance verifier checks the original archive, every included vendor file, the exact PPD and the documented patch set.

The combined application, integration code, scripts and documentation are offered under **GPL-2.0-or-later**. LICENSE and COPYING contain the full GPL version 2 text. This is a repository audit based on the available notices, not a claim of ownership over Magicard's work or a determination of every possible trademark or patent issue.

## Sharing or publishing

GPL permissions authorize compliant copying, modification and redistribution. This project's distribution policy is to supply matching source with each shared APK, including coworker kits:

1. Keep copyright notices, license text and warranty disclaimers.
2. License the combined derivative application under the GPL.
3. Provide the complete corresponding source for that exact APK, including modifications, native source, PPD, interfaces and build/install scripts. Supply the matching source ZIP beside the APK; do not substitute a link to a newer branch.
4. Keep dated notices on changed upstream files.
5. Preserve recipients' rights to modify and redistribute. Do not add a no-sharing condition.

Normal Android SDK/NDK/JDK dependencies are documented external build prerequisites. A private signing key is not included; recipients can build and sign their own copies. A different key requires uninstalling the existing package before installation, with loss of app-local preferences/cache. Keep the maintainer's key backed up privately for compatible updates.

The source ZIP accompanying this review APK is the preferred form for modification and contains the native source and Android integration, not just patches. This release uses accompanying source rather than relying on a three-year written source offer.

Purely internal use or modification within one organization does not by itself require a public source release; the GPL FAQ distinguishes that from distribution outside the organization. Supplying source in the kit is the project's chosen distribution method, not a claim that every internal use requires publication. [GNU FAQ on private/internal use](https://www.gnu.org/licenses/gpl-faq.html#GPLRequireSourcePostedPublic)

The GPL does **not** add a duty to notify Magicard before a compliant redistribution. Questions about unannotated supporting material should be directed to the relevant rightsholder for clarification.

## Primary references

- [GNU GPL version 2, sections 1–3](https://www.gnu.org/licenses/old-licenses/gpl-2.0.html): redistribution, modification notices and corresponding source.
- [GNU licensing FAQ](https://www.gnu.org/licenses/gpl-faq.html): source access, internal use and redistribution.
