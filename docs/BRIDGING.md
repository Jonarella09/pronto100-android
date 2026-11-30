# USB-to-Wi-Fi bridge options

The intended route is **phone conversion → local Wi-Fi → bridge → USB Pronto 100**. No Ethernet or cloud service is necessary. The bridge needs USB **host** capability; an ordinary Wi-Fi microcontroller connected by an arbitrary USB cable is insufficient. The printer remains separately powered.

The current APK is USB-only. No bridge firmware or Android network destination has been implemented.

| Approach | What is needed | Best use |
| --- | --- | --- |
| Existing Mac relay | A local network receiver and USB forwarder; Mac stays on | First proof without buying hardware |
| Raspberry Pi Zero 2 W / Wi-Fi Linux board | Power, microSD, USB host adapter; raw daemon or libusb forwarder | Straightforward first standalone prototype |
| ESP32-S3 with a real USB host port | Suitable board, 5 V VBUS, custom USB/network firmware; optional storage | Compact dedicated bridge after compatibility work |
| USB-host OpenWrt router | Supported router/firmware and p910nd or custom forwarder | Reuse compatible hardware already available |

A basic ESP8266 or ESP32-C3 is not a substitute for the required USB-host board. An ESP32-S3-USB-OTG board provides the relevant host hardware. USB full-speed enumeration and actual Pronto compatibility still need testing. Color fixtures are about 2.6 MB, so firmware should stream with backpressure or spool to storage instead of assuming the whole job fits in internal RAM.

The phone should keep raster conversion; the bridge only forwards completed printer bytes. Linux can use a raw print daemon if the printer presents a usable printer-class interface, or a libusb forwarder otherwise. A bridge can join an existing Wi-Fi LAN or create its own access point, which coworkers' phones join.

Android needs a new local network transport and destination, initially perhaps a manual bridge address. A raw TCP channel is simple, but production use also needs access control, a serialized queue, bounded reception, timeouts, status and duplicate-job handling. Partial transmission followed by a blind retry can duplicate cards. USB transfer completion is distinct from a physically completed card.

For the first prototype, use the Mac relay or a small Linux board. Choose ESP32-S3 when the goal warrants firmware development and hardware testing. No board purchase alone makes the current app wireless.

## Primary references

- [ESP32-S3-USB-OTG board guide](https://docs.espressif.com/projects/esp-dev-kits/en/latest/esp32s3/esp32-s3-usb-otg/user_guide.html)
- [Espressif USB host requirements](https://docs.espressif.com/projects/arduino-esp32/en/latest/api/usb_host.html)
- [ESP-IDF USB host stack](https://docs.espressif.com/projects/esp-idf/en/stable/esp32s3/api-reference/peripherals/usb_host.html)
- [Raspberry Pi Zero 2 W specifications](https://www.raspberrypi.com/products/raspberry-pi-zero-2-w/)
- [OpenWrt p910nd package](https://github.com/openwrt/packages/tree/master/net/p910nd)
