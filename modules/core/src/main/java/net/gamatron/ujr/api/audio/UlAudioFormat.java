package net.gamatron.ujr.api.audio;
/** SDK channel count/sample rate, represented as unsigned 32-bit Java longs. */
public record UlAudioFormat(long channels, long sampleRate) {
    public UlAudioFormat {
        if (channels <= 0 || channels > 0xffff_ffffL || sampleRate <= 0 || sampleRate > 0xffff_ffffL)
            throw new IllegalArgumentException("Audio format values must be positive uint32");
    }
}
