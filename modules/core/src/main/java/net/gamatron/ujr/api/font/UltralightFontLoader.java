package net.gamatron.ujr.api.font;
/** SDK font callbacks may overlap on renderer and native worker threads. */
public interface UltralightFontLoader {
    String fallbackFont();
    String fallbackFontForCharacters(String characters, int weight, boolean italic);
    /** Immutable path/byte description, or null to try another font. */
    UltralightFontSource load(String family, int weight, boolean italic);
}
