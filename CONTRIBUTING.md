# Contributing

Contributions to the Android integration, tooling and documentation are accepted under GPL-2.0-or-later. Preserve upstream notices and add a dated change notice when modifying a vendor file. Do not submit proprietary driver binaries, firmware, private signing material or real cardholder data.

Explain the behavior changed and how it was checked. Device reports should name the phone, Android version, app version, adapter and ribbon, plus sanitized USB descriptors where useful. Distinguish conversion/build success from a physically printed card.

Keep automatic retries out of ambiguous partial print failures. A duplicate physical card is a meaningful side effect. Changes to print selection, copies, cancellation, native encoding or USB matching warrant focused verification; documentation-only changes do not require device tests.

See docs/BUILD.md for compilation and validation. Keep matching source available whenever distributing binaries.
