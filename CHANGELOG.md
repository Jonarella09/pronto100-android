# Changelog

## Documentation and validation audit — 2026-11-30

- Describe Ethernet, Wi-Fi client bridges and USB relays as unimplemented, untested integration possibilities.
- Document the roles of Linux source, the installed Mac PPD/filter, synthetic CUPS fixtures and Pixel tests.
- Record 30 matching PPD default selections and the manufacturer's conflicting raster dimensions.
- Clarify USB vendor-only discovery, model checks at send time, PDF rendering and test limits.
- Allow the Mac reference checker to use the installed queue PPD and validate CRC/length/dimensions on both streams.
- Preserve the existing Android/native implementation and historical 0.3.1 binary evidence.

## 0.3.1 — experimental prerelease, 2026-11-30

- Add an offline Licenses and source screen from the main and print-settings screens.
- Add dated notices to the three adapted vendor files while preserving upstream copyright text.
- Document license provenance, distribution terms, defaults, architecture, testing limits and bridge options.
- Make SDK/JDK paths configurable, add Linux NDK host selection, keep signing passwords in environment variables, and support explicit output/signing-key paths.
- Remove local source directory prefixes from compiled native diagnostics.
- Add source provenance, source packaging and APK inspection tools.

Published as an experimental prerelease with the universal APK, matching source and licenses. No phone runtime test or physical job submission was performed for this revision; prior device evidence is described in docs/TESTING.md.

## 0.3.0 — 2026-11-30

- Package ARM64, ARM32, x86 and x86_64 in one APK.
- Use fixed-width timestamp assignments across native targets.
- Validate nine Mac-reference conversions and inspect all ABI libraries.

## 0.2.0 — 2026-11-30

- Integrate Pronto 100 into Android's system print menu.
- Render selected PDF pages/copies and share print defaults with the standalone app.
- Validate Android service registration, capabilities and rendering on a Pixel.

## 0.1.0 — 2026-11-30

- Initial Android native raster conversion, image/PDF preparation and direct USB path.
- Compare generated jobs with the installed Mac driver.
