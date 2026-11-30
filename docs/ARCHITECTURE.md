# Architecture

## Android entry points

ProntoPrintService participates in the platform print framework. The exported service is protected by android.permission.BIND_PRINT_SERVICE. It advertises one USB destination and marks it unavailable when no matching device is attached. Discovery refreshes while active.

Android supplies a PDF. The service copies its file descriptor to a seekable private cache file for PdfRenderer, selects the requested pages and copies, and renders each card. Capabilities are CR80 (2125 × 3375 mils), 300 dpi, color/monochrome and simplex. Rendering respects portrait/landscape by producing the fixed portrait native raster.

MainActivity is an additional standalone preparation/export tool. It imports an image or PDF first page and previews a landscape card. PrintSettingsActivity stores defaults used by both paths. LicensesActivity displays attribution, redistribution rights, warranty disclaimer and the GPL text offline.

## Native conversion

PrinterEngine writes a private RGB fixture and invokes NativeDriver through JNI. native/adapter.c implements the subset of CUPS raster/PPD APIs required by the fixed Pronto 100 workflow; it does not link the full CUPS library. Defaults come from the unchanged bundled Pronto100 PPD.

The Magicard filter's main function is renamed at compile time. A forced include redirects its output into the per-job file. A native mutex protects vendor globals; a shared Android lock serializes direct and service printing. -fwrapv preserves the vendor dithering algorithm's expected signed wraparound.

The native input is a small P100RGB1 header followed by 642 × 1013 RGB bytes. The Pronto 100 output is an RP2 XML job description, Y/M/C/K planes as applicable and a little-endian CRC-32/BZIP2 checksum. The unrelated older binary header in the vendor source is not used by this model's output path.

## USB

Discovery starts with Magicard vendor ID 0x0c1f. Before transmission, a product string or Printer Class GET_DEVICE_ID must identify Pronto 100, preventing sends to an unrelated Magicard model. The current matching logic and interface assumptions still need broader physical descriptor testing.

UsbPrinter dynamically selects a bulk OUT endpoint on printer-class or supported vendor-class interfaces, requests Android USB permission, handles short writes and closes the interface. Timeouts and cancellation can leave the device with a partial or accepted job; automatic retry is avoided. The protocol implementation does not poll for confirmed finished-card status.

A resumed ambiguous print-service job is failed rather than automatically replayed. Temporary files are deleted after normal completion/cancellation where possible. Cache files may survive process termination.

## Privacy and transport

The manifest declares no Internet permission. There is no cloud account, analytics or network client. Android may show its generic print-service privacy warning because services can receive document data. This service receives that data locally for USB conversion.

The app-open USB association prompt is distinct from USB device authorization. OS policy controls when permission expires. The standalone activity need not remain visible while the service handles a print job.

Networking and bridges are future work; see BRIDGING.md.
