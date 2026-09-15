package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.core.platform.abstraction.UlKeyboard;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIUlKeyboard implements UlKeyboard {
    @Override
    public String keyIdentifierFromVirtualKeyCode(int virtualKeyCode) {
        ObjectCollector.enterNativeBoundary();
        return nativeKeyIdentifierFromVirtualKeyCode(virtualKeyCode);
    }

    private native String nativeKeyIdentifierFromVirtualKeyCode(int virtualKeyCode);

    @Override
    public String keyFromVirtualKeyCode(int virtualKeyCode, boolean shift) {
        ObjectCollector.enterNativeBoundary();
        return nativeKeyFromVirtualKeyCode(virtualKeyCode, shift);
    }

    private native String nativeKeyFromVirtualKeyCode(int virtualKeyCode, boolean shift);
}
