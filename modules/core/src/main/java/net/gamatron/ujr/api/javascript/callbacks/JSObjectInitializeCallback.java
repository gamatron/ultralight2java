package net.gamatron.ujr.api.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;

/**
 * Callback called when an object of a user-defined class is initialized.
 */
@FunctionalInterface
public interface JSObjectInitializeCallback {
    /**
     * Called when an object of a user-defined class is initialized.
     *
     * @param context the JavaScript context
     * @param object the object being initialized
     */
    void onInitialize(JSContext context, JSObject object);
}
