# Development method and technical evidence

This project combines a source port with behavioral comparisons. The Linux package supplied modifiable conversion code; the installed Mac driver supplied an independent executable reference; Android supplied the print framework and USB host APIs. These roles are different, and none alone establishes complete hardware compatibility.

## What came from Linux and what came from the Mac

| Input | Actual use | Reproducible evidence |
| --- | --- | --- |
| Official Magicard Linux CUPS driver 1.5.0 | Source for the native raster filter, color conversion/tables, printer command generation and bundled Pronto100 PPD | [UPSTREAM.txt](../UPSTREAM.txt), archive hash and [provenance verifier](../tools/verify_upstream.py) |
| Installed Mac rastertoultra filter | Encode synthetic CUPS raster fixtures and compare the resulting printer streams with the port | [validate.py](../tools/validate.py), [write_cups.c](../tools/write_cups.c) and [test reports](../test-results/) |
| Installed Mac queue PPD | Check model number, media/resolution and default selections against the bundled Linux PPD | [audit report](../test-results/documentation-audit-2026-11-30.json) and [recorded print defaults](../test-results/mac-default-profile.json) |
| Pixel 10 Pro XL / Android 16 | Exercise native conversion, import/rendering and system PrintService integration | Historical Pixel/native and 0.2.0 reports in [TESTING.md](TESTING.md) |
| Maintainer feedback | Reported successful use after the 0.2.0 tests | Qualitative feedback; no measured physical-output report is recorded |

The installed PPD identifies file version 1.5.0 and model 131, matching the Linux PPD. All 30 parsed *Default selections matched at audit time; the two PPD files are not byte-identical. This is evidence about that queue's PPD defaults, not every Mac print preset, application override or printer's internal settings.

No Mac or Windows executable is embedded in the Android application. The Mac raster filter is used only by the development comparison tool. The desktop CUPS service and Mac are not required when the phone prints directly by USB.

## Reusing the conversion engine without a desktop spooler

[build.py](../tools/build.py) compiles the listed vendor translation units into libpronto.so with the Android NDK. The Java [NativeDriver](../app/src/main/java/dev/pronto/android/NativeDriver.java) invokes the C entry point through JNI.

The port does not run a CUPS daemon on Android. [adapter.c](../native/adapter.c) and the small [shim headers](../native/shim/cups/) implement only the APIs the fixed Pronto100 path needs:

- Read model/default selections from the bundled, trusted PPD; reject a model other than 131.
- Parse the simple name=value options used by this application.
- Read one fixed raster from a private file.
- Provide a no-data back-channel stub; live printer status is not obtained through CUPS.

The private input format is eight ASCII bytes P100RGB1, two little-endian 32-bit integers (width 642, height 1013), then row-major RGB bytes. This is the project's adapter format, not a manufacturer USB protocol or a general CUPS raster file.

The vendor main function is renamed to magicard_filter_main during compilation. [output.h](../native/output.h) redirects its output to a per-job file. A native mutex protects vendor globals; the shared Android print lock serializes USB jobs from the service and standalone screen. Color processing remains in the upstream engine rather than being recreated in Java.

## Portability details that mattered

The vendor monochrome error_diffusion function uses a signed integer recurrence with multiplication by 1103515245. The build uses -fwrapv to define signed wraparound for that code; the Mac reference comparisons exercise monochrome output. This preserves the intended behavior for the tested compiler/fixtures, rather than proving every possible compiler or image equivalent.

Two vendor timestamp assignments previously passed a pointer to a fixed-width field as time_t*. The adaptations assign (int32_t)time(NULL) instead, avoiding a write through a potentially differently sized time_t pointer on 32/64-bit targets. Verbose vendor debugging is opt-in. These are the three modified vendor files; dated notices and the provenance check record the exact changes.

The universal APK contains four little-endian Android targets: ARM64, ARM32, x86 and x86_64. Their libraries were linked and inspected for JNI exports and 16 KB ELF alignment; the APK was checked with zipalign -P 16. These checks do not certify runtime behavior on all four targets or on 16 KB-page devices.

## Card geometry and an unresolved documentation discrepancy

The service advertises the PPD's 153 × 243 points as 2125 × 3375 mils, at 300 dpi. These logical page dimensions and the encoder's fixed raster are distinct: do not derive or change the native geometry merely by rounding inches × dpi.

For this model family, the vendor pageSetup path sets xImage=642 and width_pts=1013; the latter variable name does not mean PDF points in the emitted XML. [PrinterEngine](../app/src/main/java/dev/pronto/android/PrinterEngine.java) supplies 642 × 1013 portrait pixels, rotating the standalone 1013 × 642 landscape canvas clockwise. The observed XML describes width 1013 and height 642.

Magicard's User Guide 1.05 lists 1016 × 642 for Pronto100 on p. 4 but 1013 × 642 for CR80 on p. 23. The implementation retains the 1.5.0 code/reference behavior. Resolving the discrepancy and measuring edge coverage requires physical output tests; matching synthetic filter output is insufficient. [Official guide](https://storage.googleapis.com/support_site_files/User_Guides/Pronto100/Pronto100_User_Guide_V1.05.pdf)

For Android print jobs, the originating app supplies PDF layout. The renderer uses fit-to-page when the PDF requests print scaling, otherwise 300/72 scaling; it draws from the page origin and adds no second margin or centering pass. This differs from the standalone image tool's centered fit/fill controls. See [PrinterEngine.renderPrintPage](../app/src/main/java/dev/pronto/android/PrinterEngine.java).

## Printer stream and the Mac comparisons

The exercised model path uses OutputPro360HeaderCommand in [commandmb1.c](../native/vendor/commandmb1.c). Its output begins with XML and ends that header with the eight bytes represented as </prn> followed by newline and NUL. Image planes follow, then a four-byte little-endian CRC. It does not use the older 0PT1MA00 header found in other vendor paths.

The checksum algorithm is CRC-32/BZIP2: polynomial 0x04c11db7, initial and final XOR 0xffffffff, non-reflected processing. It covers XML (including its terminating NUL) and binary payload, excluding the appended checksum itself. [Vendor checksum update](../native/vendor/command_helper.c), [CRC code](../native/vendor/crc32.c), [validation implementation](../tools/validate.py), [algorithm catalogue](https://reveng.sourceforge.io/crc-catalogue/17plus.htm#crc.cat.crc-32-bzip2)

The test compares three generated images (color bars, black/white and an asymmetric gradient) in three modes (YMCK, YMC and K). The RGB data and explicit options are shared by both encoders. write_cups.c uses the Mac's actual CUPS library to wrap that RGB data in a CUPS raster for the installed Mac filter; the Android adapter reads the simpler private format.

The original runs gave both filters the bundled Linux PPD to isolate conversion behavior. The documentation audit also runs the Mac side with the installed queue PPD. The XML time value is normalized and each file's final checksum is excluded from byte comparison because time affects it; remaining bytes must match. The updated checker separately validates the header dimensions, payload length and CRC on **both** streams. Older reports' crc32_valid field describes the port stream; the new audit report also records mac_crc32_valid.

These tests invoke a filter directly. They do not capture a full browser → Mac spooler → physical printer job, prove every PPD option, or measure printed colors. Android rendering, JNI and USB behavior need their own evidence. The existing on-device tests cover selected functions and system UI integration, not a measured full hardware test matrix.

## Defaults and USB are separate from conversion matching

The Android settings explicitly choose PageSize, CFColourFormat, CFOverCoat and CFHoloKote. Other values such as resin handling, HoloKote slot, HoloPatch, color correction and printhead settings come from the bundled PPD/filter path unless the upstream engine overrides them. They are not queried from the connected Mac or automatically detected from the ribbon.

A system monochrome selection forces this app's K mode and disables overlay/HoloKote commands. It is not automatic ribbon detection; changing a software setting does not replace the installed consumable.

Discovery initially counts devices with vendor ID 0x0c1f. Before bulk output, UsbPrinter requires a product string or Printer Class device ID matching Pronto 100. A single other Magicard device can therefore appear as an available candidate but be rejected at send time. USB readiness is based on enumeration, not a live card/ribbon/error-status query.

For the platform behavior, see [Android PrintService](https://developer.android.com/reference/android/printservice/PrintService) and [USB host APIs](https://developer.android.com/develop/connectivity/usb/host). For this project's actual implementation and limits, the source and [TESTING.md](TESTING.md) are the evidence.
