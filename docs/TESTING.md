# Validation and limits

Evidence was collected on November 30, 2026. Machine-readable historical reports are in test-results/. They describe the versions named in each file and must not be read as fresh device certification for every later build.

| Evidence | Result | What it establishes |
| --- | --- | --- |
| Mac reference comparisons, 0.1/0.3 | Nine fixtures matched after normalizing time; CRCs validated | Compatibility of those encoded streams with the installed Mac 1.5.0 filter |
| Pixel native comparisons | Nine ARM64 fixtures matched Mac output | Native encoder behavior on that Pixel |
| Pixel instrumentation, 0.2.0 | Passed | PNG/PDF import, JNI, page selection, defaults, service registration/capabilities/rendering |
| Android system UI, 0.2.0 | Service On; Pronto 100 (USB) listed | Print destination integration on Pixel 10 Pro XL / Android 16 |
| Maintainer feedback after 0.2.0 | Reported it “worked nicely” | User-reported success; no independently measured card-quality report |
| Universal build, 0.3.0 | All four ABIs linked; JNI exports and 16 KB alignment checked | Build/ELF correctness, not runtime coverage on four architectures |
| Review build, 0.3.1 | Four ABIs, APK signature/alignment, notices and permissions checked; smoke APK compiled | No new phone or physical-printer test for this revision |
| Documentation audit | 30 PPD defaults matched; nine comparisons also passed with the installed Mac queue PPD and both streams' CRCs checked | More precise evidence for the documented source/reference relationship; see the audit reports below |

The reference fixtures cover color bars, black/white patterns and an asymmetric gradient in YMCK, YMC and K modes. The XML time value is normalized, and each stream's final four checksum bytes are omitted from the byte comparison. Earlier runs separately validated the port's CRC; the updated tool also validates the Mac CRC, payload length and header dimensions. Historical reports are preserved as recorded.

The original comparisons passed the bundled Linux PPD to the installed Mac filter as well as the port. The new [Mac-queue PPD comparisons](../test-results/mac-reference-documentation-audit.json) use the installed queue PPD on the Mac side. The [audit metadata](../test-results/documentation-audit-2026-11-30.json) records the PPD/default comparison and reference executable fingerprint. The native source is unchanged from the 0.3.1 review build.

These are direct filter tests using synthetic CUPS fixtures, not captures of the complete Mac printing pipeline or a complete printer specification. See [development method](DEVELOPMENT.md) for the adapter, stream format and documented geometry discrepancy.

The automated work did not submit a physical card. It does not certify edge alignment, feed reliability, ribbon suitability, HoloKote appearance, color accuracy, USB recovery or throughput. Hardware USB detection/use was reported by the maintainer. Product/interface descriptors have not been captured here as a reusable physical compatibility report.

Version 0.3.1 adds an offline license screen and build/provenance tooling; the USB conversion path is unchanged apart from dated vendor notices and compile-time source path mapping. Its new build/reference inspection is recorded in review-build-0.3.1.json. It has not been installed or runtime-tested on a phone during this review. Linux/API 35 build configuration is also pending execution.

No Ethernet, Wi-Fi, USB relay, ESP32, Raspberry Pi or router-based printing was demonstrated. Manufacturer hardware specifications and candidate integration designs are not project test results. Native ELF/APK alignment inspection also does not establish runtime compatibility with a 16 KB-page phone.

## Useful next device checks

- Install and enable the service on a non-Pixel Android phone with USB host support.
- Attach Pronto 100, grant access, and verify discovery and disconnect/reconnect behavior.
- Print one blank-card alignment fixture with the actual ribbon mode; inspect orientation, edges, color, resin black and overcoat.
- Print a card-sized PDF from the system print menu; verify selected pages/copies with a small intended job.
- Exercise cancellation and disconnect without automatically resubmitting an uncertain job.
- Compare portrait and landscape output and check Android 8/API 26 behavior where available.

Record phone/OS/app version, ribbon type, sanitized USB descriptors, settings and observations. Do not include cardholder data, printer serial numbers or private document contents in public issues.
