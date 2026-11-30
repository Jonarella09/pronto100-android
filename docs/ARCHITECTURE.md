# Architecture

## Android entry points

ProntoPrintService participates in the platform print framework. The exported service is protected by android.permission.BIND_PRINT_SERVICE. It advertises one USB destination and treats exactly one Magicard-vendor USB device as an available candidate. This is not a live printer-ready/status check or model confirmation; the model is checked before sending. Discovery polls every two seconds while active.

Android supplies a PDF. The service copies its file descriptor to a seekable private cache file for PdfRenderer, selects the requested pages and copies, and renders each card. Capabilities are CR80 (2125 × 3375 mils), 300 dpi, color/monochrome and simplex. Copies repeat the selected pages in sequence. The page-range helper includes each selected PDF index once even when ranges overlap. These code paths have not all been exercised as physical multi-card jobs.

Rendering uses portrait/landscape bitmap dimensions and rotates landscape input for the fixed portrait native encoder. It uses fit scaling when the PDF requests it, otherwise 300/72 scaling, from the top-left origin without extra centering. The originating app's PDF layout and margins matter; system printing does not use the standalone image tool's fit/fill controls. See [development details and geometry limits](DEVELOPMENT.md).

MainActivity is an additional standalone preparation/export tool. It imports an image or PDF first page and previews a landscape card. PrintSettingsActivity stores defaults used by both paths. LicensesActivity displays attribution, redistribution rights, warranty disclaimer and the GPL text offline.

## Native conversion

PrinterEngine writes a private RGB fixture and invokes NativeDriver through JNI. native/adapter.c implements the subset of CUPS raster/PPD APIs required by the fixed Pronto 100 workflow; it does not link the full CUPS library. Defaults come from the unchanged bundled Pronto100 PPD.

The Magicard filter's main function is renamed at compile time. A forced include redirects its output into the per-job file. A native mutex protects vendor globals; a shared Android lock serializes direct and service printing. -fwrapv preserves the vendor dithering algorithm's expected signed wraparound.

The native input is a P100RGB1 signature, little-endian dimensions and 642 × 1013 pixels at three RGB bytes per pixel. The Pronto 100 output is an RP2-family XML job description, Y/M/C/K planes as applicable and a little-endian CRC-32/BZIP2 checksum. The unrelated older binary header in the vendor source is not used by this model's output path. The [development notes](DEVELOPMENT.md) link the generating code and comparison method.

## USB

Discovery starts with Magicard vendor ID 0x0c1f, without filtering a captured product ID. Before transmission, a product string or Printer Class GET_DEVICE_ID response must match the Pronto 100 name pattern. This is a string-based guard, not authenticated hardware identification. Broader physical descriptor and interface testing is still needed.

The activity or service requests Android USB permission; UsbPrinter then opens the device, selects and claims a bulk OUT endpoint on a printer-class (7) or vendor-specific (255) interface, and checks the model before sending data. It writes in chunks up to 16 KiB, handles short writes and uses a 15-second timeout per bulk transfer. The interface/connection is released in a finally block. Timeouts and cancellation can leave the printer with a partial or accepted job; automatic retry is avoided. There is no polling for finished-card, ribbon or printer-error status.

A resumed ambiguous print-service job is failed rather than automatically replayed. Temporary files are deleted after normal completion/cancellation where possible. Cache files may survive process termination.

## Privacy and transport

The manifest declares no Internet permission. There is no cloud account, analytics or network client. Android may show its generic print-service privacy warning because services can receive document data. This service receives that data locally for USB conversion.

The app-open USB association prompt is distinct from USB device authorization. OS policy controls when permission expires. The standalone activity need not remain visible while the service handles a print job.

Networking is unimplemented research. Both the printer's native Ethernet and USB-relay routes are possible integration directions, with no network printing demonstrated here; see [BRIDGING.md](BRIDGING.md).
