# Possible network integrations — untested research

The maintainer is exploring network printing. **No Wi-Fi, Ethernet, relay, ESP32, Raspberry Pi or router integration has been implemented or demonstrated by this project.** These are design possibilities and questions to investigate, not supported configurations or purchase recommendations. The Android APK currently sends jobs only through direct USB.

## The printer already has documented Ethernet connectivity

Magicard lists USB and 10/100 Ethernet for the Pronto100. That manufacturer capability is separate from support in this Android app. Ethernet was not available for the project's tests; the particular printer's network setup, reachable services and print protocol have not been checked. [Official Pronto100 specifications](https://magicard.com/printers-and-software/pronto100/)

Consequently, a USB-host bridge is **one possible route**, rather than a requirement for every future wireless design.

| Possible route | Proposed connection | What remains unverified |
| --- | --- | --- |
| Printer's native Ethernet on a LAN | Phone on Wi-Fi → access point/router → Ethernet → printer | Printer configuration, reachable network print protocol, Android transport/discovery and real jobs |
| Ethernet-to-Wi-Fi client bridge | Phone on Wi-Fi → wireless network/bridge → short Ethernet cable → printer | Bridge mode and addressing, network isolation, printer protocol, Android integration and real jobs |
| Computer or Linux USB relay | Phone on Wi-Fi → Mac/Linux receiver → USB → printer | Receiver/USB backend, queueing, access control and Android transport |
| Dedicated USB-host device | Phone on Wi-Fi → suitably equipped microcontroller/router → USB → printer | Host hardware/firmware, enumeration, streaming and recovery under actual printer load |

The Ethernet-to-Wi-Fi route could avoid an office wall jack by providing a wireless uplink beside the printer. It would still require a usable Ethernet connection between printer and bridge, suitable bridge hardware and a reachable network. This is a proposed topology, not an observed result.

The official user guide describes network setup using a temporary USB connection and desktop driver configuration before switching to Ethernet. That setup was not performed here. Follow the applicable manufacturer procedure when testing a specific unit. [Pronto100 User Guide 1.05, pp. 25–27](https://storage.googleapis.com/support_site_files/User_Guides/Pronto100/Pronto100_User_Guide_V1.05.pdf)

## Software work common to these possibilities

A prospective design could keep PDF/raster conversion on the phone. For native Ethernet, the phone would send the encoded job to the printer's verified network endpoint. For a USB relay, a receiver would forward it over USB. Neither endpoint's behavior has been established here; do not assume that arbitrary TCP forwarding, port 9100, IPP, AirPrint or Android's default print service will work with this printer.

The Android print service would need network destinations and transport/error handling. Network socket access would also need the appropriate Android permission. Discovery, access control, queue serialization, bounded buffering, partial jobs and duplicate prevention remain design work. A reconnect after a partial send must not be treated as proof that retrying is safe.

A USB relay specifically needs USB host capability. An ESP32-S3 board with a suitable host port and power circuitry is a possible research platform; a connector used only for programming is insufficient. A Wi-Fi Linux board or compatible USB-host router is another possibility. Vendor host support or an available print-forwarding package does not demonstrate Pronto100 compatibility.

For sizing only, a tested four-plane fixture contains 2,601,384 payload bytes plus its XML/checksum. A future relay would need streaming with backpressure or adequate spooling; job size varies with mode and image content.

## Evidence needed before calling a route supported

Record the actual hardware/topology, printer firmware and network settings; establish the protocol and job boundaries; then test a small intended print, status, queueing and ambiguous disconnects. A visible IP address or successful network connection alone does not establish printing. Keep any prototype results distinct from the USB-only release.

## Further primary references

- [Espressif ESP32-S3-USB-OTG host-board guide](https://docs.espressif.com/projects/esp-dev-kits/en/latest/esp32s3/esp32-s3-usb-otg/user_guide.html)
- [ESP-IDF USB host stack](https://docs.espressif.com/projects/esp-idf/en/stable/esp32s3/api-reference/peripherals/usb_host.html)
- [Raspberry Pi Zero 2 W hardware](https://www.raspberrypi.com/products/raspberry-pi-zero-2-w/)
- [OpenWrt p910nd package](https://github.com/openwrt/packages/tree/master/net/p910nd)
