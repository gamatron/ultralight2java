package net.gamatron.ujr.api.listener;
import net.gamatron.ujr.api.config.UlCodeDropMode;
/** Pro SDK: callbacks run during Renderer.update on its owner thread.
 * Do not replace/remove the listener or close the renderer/environment inside callbacks. */
public interface UltralightGCListener {
    /** True collects immediately; false lets the application schedule collectNow later. */
    default boolean onRequestGC(UltralightGCInfo info, UlCodeDropMode mode) { return true; }
    default void onPressureChanged(UltralightGCInfo info) {}
    default void onCollectComplete(UltralightGCInfo info, UlCodeDropMode mode, double durationMillis, long bytesReclaimed) {}
}
