package net.gamatron.ujr.example.glfw.web.listener;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.cursor.UlCursor;
import net.gamatron.ujr.api.listener.UltralightViewListener;
import net.gamatron.ujr.example.glfw.web.CursorTranslator;
import net.gamatron.ujr.example.glfw.web.WebWindow;

public class WebViewListener implements UltralightViewListener {
    private final WebWindow window;
    private String lastConsoleMessage;

    public String lastConsoleMessage() { return lastConsoleMessage; }

    @Override
    public void onAddConsoleMessage(UltralightView view,
            net.gamatron.ujr.api.listener.UlMessageSource source,
            net.gamatron.ujr.api.listener.UlMessageLevel level, String message,
            long line, long column, String sourceId) {
        lastConsoleMessage = message;
        org.apache.logging.log4j.LogManager.getLogger(WebViewListener.class)
                .info("HTML console [{}]: {}", level, message);
    }


    public WebViewListener(WebWindow window) {
        this.window = window;
    }

    @Override
    public void onChangeCursor(UltralightView view, UlCursor cursor) {
        int cursorId = CursorTranslator.ultralightToGlfwCursor(cursor);
        window.getWindow().setCursor(cursorId);
    }
}
