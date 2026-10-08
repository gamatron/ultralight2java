package net.gamatron.ujr.api.url;

import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.dom.DomObject;
import java.util.function.LongConsumer;

/** Owning, mutable SDK WHATWG URL. Use on its acquiring thread and close when done.
 * Parsing an invalid URL still returns an owning object; test isValid() before use.
 * Initialize the renderer before parsing internationalized host names. */
public abstract class UltralightURL extends DomObject {
    protected UltralightURL(long handle, LongConsumer destroy) { super(handle, destroy); }
    public static UltralightURL parse(String url_string) { return UltralightPlatform.instance().parse(url_string); }
    public abstract UltralightURL resolve(String relative);
    public static UltralightURL fromFilePath(String file_path) { return UltralightPlatform.instance().fromFilePath(file_path); }
    public abstract UltralightURL copy();
    public abstract boolean isValid();
    public abstract boolean isEmpty();
    public abstract String getString();
    public abstract boolean sameAddress(UltralightURL other);
    public abstract String getOrigin();
    public abstract String getScheme();
    public abstract String getHost();
    public abstract String getHostWithPort();
    public abstract boolean hasPort();
    public abstract int getPort();
    public abstract String getUsername();
    public abstract String getPassword();
    public abstract String getPath();
    public abstract String getQuery();
    public abstract String getFragment();
    public abstract boolean setScheme(String scheme);
    public abstract void setHost(String host);
    public abstract void setPort(int port);
    public abstract void clearPort();
    public abstract void setUsername(String username);
    public abstract void setPassword(String password);
    public abstract void setPath(String path);
    public abstract void setQuery(String query);
    public abstract void setFragment(String fragment);
    public abstract boolean hasQueryParameter(String key);
    public abstract String getQueryParameter(String key);
    public abstract void appendQueryParameter(String key, String value);
    public abstract String getFilePath();
    public static String encodeComponent(String component) { return UltralightPlatform.instance().encodeComponent(component); }
    public static String decodeComponent(String encoded) { return UltralightPlatform.instance().decodeComponent(encoded); }
}
