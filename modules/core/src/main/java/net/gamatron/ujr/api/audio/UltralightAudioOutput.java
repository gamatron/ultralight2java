package net.gamatron.ujr.api.audio;
/** Pro SDK media output. Methods may run concurrently on native SDK threads.
 * Push must wait for room when full, and a waiting push must return on flush/stop.
 * Do not call renderer/lifecycle operations from callbacks. */
public interface UltralightAudioOutput {
    void createStream(long streamId, UlAudioFormat format);
    /** Copied interleaved float samples; the array may be retained by the backend. */
    void pushSamples(long streamId, float[] samples, long numFrames);
    void setVolume(long streamId, float volume);
    void setPaused(long streamId, boolean paused);
    void flush(long streamId);
    void stop(long streamId);
    void destroyStream(long streamId);
    /** Frames actually played, reset by flush, held while paused. Unsigned 64-bit bit pattern. */
    default long getPlaybackPosition(long streamId) { return 0; }
    default UlAudioFormat preferredOutputFormat() { return new UlAudioFormat(2, 48000); }
}
