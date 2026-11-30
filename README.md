# Pronto Direct

Android USB printing for the **Magicard Pronto 100**. Enable its Android print service, then select **Pronto 100 (USB)** from the Print menu in Chrome or another app that supports Android printing.

This is an unofficial community project maintained by [Jonalbert Estrella V.](https://github.com/Jonarella09). Magicard has not endorsed or certified it.

**Status:** experimental. Version 0.2.0 was exercised on a Pixel 10 Pro XL running Android 16; the maintainer subsequently reported successful use. Version 0.3.0 added four native architectures. Version 0.3.1 is an experimental prerelease with accessible license notices and more portable build tooling. Other phones and physical output quality still need validation. See [test evidence and limits](docs/TESTING.md).

## Download

**[Download the v0.3.1 universal APK](https://github.com/Jonarella09/pronto100-android/releases/download/v0.3.1/Pronto-Direct-0.3.1-universal.apk)** to install the app on an Android phone. It is an experimental prerelease, not a device-certified stable release.

The [v0.3.1 release page](https://github.com/Jonarella09/pronto100-android/releases/tag/v0.3.1) contains installation notes, the matching complete source ZIP, license/attribution files and SHA-256 checksums. The source ZIP is for development and redistribution; it is not the Android installer. GitHub Packages is not used.

## Requirements

- Android 8.0 or later, USB host support, and Android's printing framework.
- Powered Pronto 100, suitable USB cable, and a USB host adapter for the phone.
- A ribbon matching the selected print mode, and suitable CR80 cards.

The app is not tied to a Pixel model. A universal APK includes arm64-v8a, armeabi-v7a, x86 and x86_64; this is architecture coverage, not a guarantee for every Android device.

## Install and print

1. Download and install the APK from the release page. Keep the matching source ZIP and license with it when sharing.
2. In Android Settings, search for **Printing** and enable **Pronto 100 USB**. Menu names vary by manufacturer.
3. Connect the powered printer directly to the phone and allow USB access.
4. In the browser or another app, choose **Print**, then **Pronto 100 (USB)**.
5. Choose CR80, orientation, page range and copies. Review the preview before submitting.

Each PDF page becomes one card. A long website may span many cards; choose a page range or prepare a card-sized design. Apps without Android printing support cannot use the service directly. The standalone app can import an image or the first page of a PDF, fit/crop/rotate it, export a printer-ready file, and send one card over USB.

USB permission and Android's “open this app” prompt are separate. Android may ask again after unplugging the printer; choosing a default USB handler can reduce selection prompts on supported devices. The service does not need the standalone screen open once it has access.

## Ribbon and defaults

The settings start with the inspected Mac queue's defaults: **color with resin black, protective overcoat on, HoloKote on, slot 1, HoloPatch off**. They are saved locally and shared by the standalone app and system print service. They are not read from a connected Mac.

| Setting | Meaning |
| --- | --- |
| Color YMCKO / resin black | Yellow, magenta and cyan make color; a resin black panel produces crisp black; O is the protective overlay. Use an appropriate color ribbon. |
| Color YMC / composite black | Builds black from color panels rather than using the resin black plane. Overlay remains a separate setting. |
| Monochrome K | Black ribbon mode; this app disables overcoat and HoloKote commands in this mode. |
| Protective overcoat | Requests the transparent protective layer supplied by a suitable ribbon. |
| HoloKote | Requests the printer's security watermark in the overlay. Slot 1 is used. It is not extra ink and depends on the printer's configuration. |
| HoloPatch | Separate card/security feature; left off by this project. |

These choices do not change the ribbon physically installed. Match the mode to the actual ribbon; use **Use Mac defaults** if you have the same color-ribbon setup as the inspected Mac. No automatic ribbon or HoloKote-slot detection is implemented.

## How it works

```text
Website/app → Android print PDF → CR80 raster → JNI/native encoder → USB → Pronto 100
```

The native encoder adapts Magicard's **Linux driver 1.5.0**, whose raster filter is GPL-2.0-or-later. Its color conversion and printer-ready RP2 encoding run on Android. New Android code supplies PrintService integration, PDF rendering, preferences and USB transport. This is a port of a user-space driver component, not a Mac/Windows binary or a kernel driver.

CR80 is advertised from the PPD as 2.125 × 3.375 inches, 300 dpi, simplex, with no extra margins. The encoder accepts a fixed 642 × 1013 portrait raster; the standalone 1013 × 642 landscape preview is rotated before conversion. The output has an RP2 XML header, image planes and a CRC-32/BZIP2 checksum. This geometry follows the ported 1.5.0 code and the Mac filter comparisons; physical edge coverage has not been measured. The manufacturer manual gives conflicting pixel dimensions, recorded in the [development notes](docs/DEVELOPMENT.md#card-geometry-and-an-unresolved-documentation-discrepancy).

The [development notes](docs/DEVELOPMENT.md) explain how the Linux source, installed Mac PPD/filter, CUPS fixtures and Pixel checks were used together, including what the comparisons do and do not establish.

The APK has **no Internet permission** and no network transport. Jobs travel locally over USB. Android's general print-service warning about possible servers does not describe a server used by this app. Temporary job files are private app cache files; successful cleanup removes them, while crashes can leave cache data until Android or the app clears it.

## Scope and limits

Only Pronto 100 is supported. Multiple printers, duplex, magnetic encoding, firmware updates, arbitrary CUPS options and status-confirmed physical completion are outside the current implementation. “Sent” means USB transfer completed, not that a finished card was observed. An uncertain failure is not automatically retried, to avoid duplicate cards.

Networking is experimental research, with no working integration demonstrated by this project. Potential routes include the printer's documented Ethernet interface, an Ethernet-to-Wi-Fi client bridge, or a USB-host relay. The current APK implements none of them. See [possible network integrations and open questions](docs/BRIDGING.md).

## Build, license and contributing

- [Build instructions](docs/BUILD.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Development method and technical evidence](docs/DEVELOPMENT.md)
- [Validation and known limits](docs/TESTING.md)
- [License, provenance and sharing](docs/LICENSING.md)
- [Upstream source and modifications](UPSTREAM.txt)
- [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

The combined application is distributed under **GPL-2.0-or-later**. Preserve upstream notices and give recipients the complete corresponding source alongside the APK. See [LICENSE](LICENSE) and [NOTICE](NOTICE). No warranty is provided.
