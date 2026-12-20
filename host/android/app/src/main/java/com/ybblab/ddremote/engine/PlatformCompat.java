// SPDX-FileCopyrightText: 2026 ybblab
// SPDX-License-Identifier: Apache-2.0

package com.ybblab.ddremote.engine;

import android.hardware.display.DisplayManager;
import android.os.Build;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Framework virtual display flags and capability checks across Android 12+. */
final class PlatformCompat {
    private static final int OWN_CONTENT_ONLY = 1 << 3;
    private static final int SUPPORTS_TOUCH = 1 << 6;
    private static final int DESTROY_CONTENT_ON_REMOVAL = 1 << 8;
    private static final int TRUSTED = 1 << 10;
    static final int OWN_DISPLAY_GROUP = 1 << 11;
    private static final int ALWAYS_UNLOCKED = 1 << 12;
    private static final int OWN_FOCUS = 1 << 14;

    static final String INPUT_INJECTION_DENIED = "INPUT_INJECTION_DENIED: enable USB debugging (security settings) or disable permission monitoring, then restart wireless debugging.";

    private PlatformCompat() {}

    static boolean hasOwnDisplayFocus(int sdk) {
        return sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE;
    }

    static int virtualDisplayFlags(int sdk) {
        // OWN_CONTENT_ONLY blocks physical-screen mirroring; DESTROY_CONTENT_ON_REMOVAL keeps tasks from moving to display 0.
        // TRUSTED and OWN_DISPLAY_GROUP keep the virtual display running while the physical screen is off (Android 12+);
        // ALWAYS_UNLOCKED (Android 13+) keeps it unlocked even when Keyguard is locked.
        int flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC | OWN_CONTENT_ONLY | SUPPORTS_TOUCH
                | DESTROY_CONTENT_ON_REMOVAL | TRUSTED | OWN_DISPLAY_GROUP;
        if (sdk >= Build.VERSION_CODES.TIRAMISU) flags |= ALWAYS_UNLOCKED;
        // Android binds a keyboard only to the globally focused display, so a tap here may take the focus.
        if (hasOwnDisplayFocus(sdk)) flags |= OWN_FOCUS;
        return flags;
    }

    /**
     * Flags for a VirtualDisplay hosted inside a VirtualDeviceManager VirtualDevice.
     * Omits OWN_DISPLAY_GROUP so Android 17's LogicalDisplayMapper assigns the VirtualDevice's own
     * non-default display group instead of falling back to Group 0 via DisplayGroupAllocator.
     */
    static int virtualDeviceDisplayFlags(int sdk) {
        return virtualDisplayFlags(sdk) & ~OWN_DISPLAY_GROUP;
    }

    /** Android 12 (API 31) compatible equivalent of InputStream.readNBytes(int) (added in API 33). */
    static byte[] readUpTo(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(maxBytes, 4096));
        byte[] buf = new byte[Math.min(maxBytes, 4096)];
        int remaining = maxBytes;
        while (remaining > 0) {
            int n = input.read(buf, 0, Math.min(buf.length, remaining));
            if (n < 0) break;
            out.write(buf, 0, n);
            remaining -= n;
        }
        return out.toByteArray();
    }
}
