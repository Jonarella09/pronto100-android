/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;

final class NativeDriver {
    static { System.loadLibrary("pronto"); }
    static native int encode(String ppd, String input, String output, String options);
}
