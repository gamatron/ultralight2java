package net.gamatron.ujr.api.config;

/**
 * Configuration of specific Ultralight views.
 */
public class UlViewConfig {
    // SDK 2 configuration. Defaults match the bundled SDK.
    public long displayId = 0;
    public UlColorScheme preferredColorScheme = UlColorScheme.AUTO;
    public String backgroundColor = "";
    public boolean enableCompositor = true;
    public boolean enableCompositorDebugInfo = false;
    public boolean enableCanvasFilters = true;
    public boolean matchNativeEditingBehavior = false;
    public UlClipboardReadPolicy clipboardReadPolicy = UlClipboardReadPolicy.ALLOW_FOR_APP_CONTENT;
    public boolean enableHiddenTimerThrottling = false;
    public long maxRenderFps = 0;
    public boolean javascriptCanOpenWindowsAutomatically = false;
    public boolean allowUniversalAccessFromFileUrls = true;
    public String fontFamilyCursive = "Comic Sans MS";
    public String fontFamilyFantasy = "Impact";
    public String fontFamilyPictograph = "";
    public long fontSizeDefault = 16;
    public long fontSizeFixed = 13;

    // TODO: Fix doc comment references
    /**
     * Whether to render using the GPU renderer (accelerated) or the CPU renderer (unaccelerated).
     * <p>
     * When true, the View will be rendered to an offscreen GPU texture using the GPU driver set in
     * Platform::set_gpu_driver. You can fetch details for the texture via View::render_target.
     * <p>
     * When false (the default), the View will be rendered to an offscreen pixel buffer using the
     * multithreaded CPU renderer. This pixel buffer can optionally be provided by the user.
     */
    public boolean isAccelerated = false;

    /**
     * Whether or not this View should support transparency.
     * <p>
     * Make sure to also set the following CSS on the page:
     * {@code html, body { background: transparent; }}
     */
    public boolean isTransparent = false;

    /**
     * The initial device scale, ie. the amount to scale page units to screen pixels. This should
     * be set to the scaling factor of the device that the View is displayed on.
     * <p>
     * 1.0 is equal to 100% zoom (no scaling), 2.0 is equal to 200% zoom (2x scaling)
     */
    public double initialDeviceScale = 1.0;

    // TODO: Fix doc comment references
    /**
     * Whether or not the View should initially have input focus, @see View::Focus()
     */
    public boolean initialFocus = true;

    /**
     * Whether or not images should be enabled.
     */
    public boolean enableImages = true;

    /**
     * Whether or not JavaScript should be enabled.
     */
    public boolean enableJavascript = true;

    /**
     * Default font-family to use.
     */
    public String fontFamilyStandard = "Times New Roman";

    /**
     * Default font-family to use for fixed fonts. (pre/code)
     */
    public String fontFamilyFixed = "Courier New";

    /**
     * Default font-family to use for serif fonts.
     */
    public String fontFamilySerif = "Times New Roman";

    /**
     * Default font-family to use for sans-serif fonts.
     */
    public String fontFamilySansSerif = "Arial";

    /**
     * Default user-agent string to use.
     */
    /** Empty selects the SDK default user agent. */
    public String userAgent = "";
}
