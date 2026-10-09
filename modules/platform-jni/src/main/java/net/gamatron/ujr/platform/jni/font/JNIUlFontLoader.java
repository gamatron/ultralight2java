package net.gamatron.ujr.platform.jni.font;
import net.gamatron.ujr.api.font.*;
import net.gamatron.ujr.core.util.RendererCallbackScope;
import java.lang.ref.WeakReference;
import java.util.Objects;
public final class JNIUlFontLoader {
    private final WeakReference<UltralightFontLoader> delegate;
    public JNIUlFontLoader(UltralightFontLoader value) { delegate = new WeakReference<>(value); }
    private <T> T invoke(java.util.function.Function<UltralightFontLoader,T> call) {
        var value = Objects.requireNonNull(delegate.get(), "Font loader detached");
        RendererCallbackScope.enter(); try { return call.apply(value); } finally { RendererCallbackScope.leave(); }
    }
    public String fallbackFont() { return invoke(value -> Objects.requireNonNull(value.fallbackFont(), "fallbackFont")); }
    public String fallbackFontForCharacters(String text, int weight, boolean italic) {
        return invoke(value -> Objects.requireNonNull(value.fallbackFontForCharacters(text,weight,italic), "fallbackFontForCharacters"));
    }
    public UltralightFontSource load(String family, int weight, boolean italic) { return invoke(value -> value.load(family,weight,italic)); }
}
