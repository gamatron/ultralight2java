package net.gamatron.ujr.api.listener;

import net.gamatron.ujr.api.UltralightView;

/** Renderer-thread download notifications. The SDK does not write files;
 * save received byte snapshots yourself. IDs are unsigned 32-bit values.
 */
public interface UltralightDownloadListener {
    long nextDownloadId(UltralightView view);
    boolean onRequestDownload(UltralightView view, long id, String url);
    void onBeginDownload(UltralightView view, long id, String url, String filename, long expectedContentLength);
    /** Data is copied from the SDK buffer and remains valid after this callback. */
    void onReceiveDataForDownload(UltralightView view, long id, byte[] data);
    void onFinishDownload(UltralightView view, long id);
    void onFailDownload(UltralightView view, long id);
}
