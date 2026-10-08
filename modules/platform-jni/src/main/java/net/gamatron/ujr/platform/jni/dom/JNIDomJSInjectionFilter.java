package net.gamatron.ujr.platform.jni.dom;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.dom.*;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;
import java.lang.ref.WeakReference;
import java.util.function.Predicate;

/** Weak links avoid a native-global-reference cycle through a captured Java View. */
public final class JNIDomJSInjectionFilter {
    private final WeakReference<JNIUlView> owner;
    private final WeakReference<Predicate<DomJSAPIInjectionRequest>> delegate;
    public JNIDomJSInjectionFilter(JNIUlView owner, Predicate<DomJSAPIInjectionRequest> delegate) {
        this.owner = new WeakReference<>(owner); this.delegate = new WeakReference<>(delegate);
    }
    public boolean filter(long apiHandle, String origin, boolean mainFrame, boolean rulesAllow) {
        var view = owner.get(); var predicate = delegate.get();
        if (view == null || view.isNativeResourceClosed() || predicate == null) return false;
        try (var api = JNIDomJSAPI.borrow(apiHandle)) {
            return predicate.test(new DomJSAPIInjectionRequest(new UltralightView(view), api, origin, mainFrame, rulesAllow));
        }
    }
}
