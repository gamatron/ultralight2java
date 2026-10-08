package net.gamatron.ujr.platform.jni.wrapper.audio;
import java.lang.ref.WeakReference;
import java.util.Objects;
import net.gamatron.ujr.api.audio.*;
import net.gamatron.ujr.core.util.RendererCallbackScope;
/** Native bridge with weak Java delegate; platform retains it through teardown. */
public final class JNIUlAudioOutput {
    private final WeakReference<UltralightAudioOutput> delegate;
    public JNIUlAudioOutput(UltralightAudioOutput delegate) { this.delegate = new WeakReference<>(delegate); }
    private void invoke(java.util.function.Consumer<UltralightAudioOutput> call) {
        var target = delegate.get(); if (target == null) return;
        RendererCallbackScope.enter(); try { call.accept(target); } finally { RendererCallbackScope.leave(); }
    }
    public void createStream(long id, long channels, long rate) { invoke(target -> target.createStream(id, new UlAudioFormat(channels, rate))); }
    public void pushSamples(long id, float[] samples, long frames) { invoke(target -> target.pushSamples(id, samples, frames)); }
    public void setVolume(long id, float volume) { invoke(target -> target.setVolume(id, volume)); }
    public void setPaused(long id, boolean paused) { invoke(target -> target.setPaused(id, paused)); }
    public void flush(long id) { invoke(target -> target.flush(id)); }
    public void stop(long id) { invoke(target -> target.stop(id)); }
    public void destroyStream(long id) { invoke(target -> target.destroyStream(id)); }
    public long getPlaybackPosition(long id) {
        var target = delegate.get(); if (target == null) return 0;
        RendererCallbackScope.enter(); try { return target.getPlaybackPosition(id); } finally { RendererCallbackScope.leave(); }
    }
    public long[] preferredOutputFormat() {
        var target = delegate.get(); if (target == null) return new long[]{2, 48000};
        RendererCallbackScope.enter();
        try { var format = Objects.requireNonNull(target.preferredOutputFormat(), "preferred audio format"); return new long[]{format.channels(), format.sampleRate()}; }
        finally { RendererCallbackScope.leave(); }
    }
}
