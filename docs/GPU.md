# SDK 2 GPU driver

The adapter targets **2.0.0-beta.2 Free SDK**. The LWJGL example uses desktop OpenGL 4.1 and a dedicated shared driver context. Install the driver before creating a renderer, then call update, refreshDisplay and render each frame. Accelerated views have no CPU surface; renderTarget supplies the texture and UV rectangle.

Texture, geometry and command buffers are borrowed for each callback. Upload or copy before returning. Texture creation includes flags; updates include the dirty rectangle. Legacy Java updates upload the complete bitmap. MSAA creation is rejected unless implemented by the driver.

GPUCommandLayout describes the packed **833-byte command**, **820-byte state** and **42-byte render target**. JNI assertions check offsets and the 20/140-byte vertices. SDK 2 adds a 16-byte packed instance format, four texture slots, explicit blend factors/equations and a flush command.

Seven shader pairs are extracted from sdk/platform/shaders/generated/headers/glsl: Fill, FillPath, FilterBasic, FilterBlur, FilterDropShadow, FillPhoton and FillPhotonGrid. Generated GLSL 4.20 bindings are adapted for OpenGL 4.1. Samplers are bound explicitly; uniforms use the 800-byte std140 block.

A8 sampled atlases use R8 with zero RGB and red mapped to alpha. A8 render targets retain coverage in red. BGRA8, RG8, RGBA16F, RGBA16UI and RGBA32F uploads are supported; data pages use nearest filtering. Compressed-texture and MSAA capabilities are disabled, so the SDK supplies compatible textures.

Commands are copied and projected with flip_y=true. The driver handles scissor, clips, blending and padded UVs. Window presentation shares root-context textures. Integration into an application's existing GL context requires state preservation.

Callback failures are rethrown after the native call; EndSynchronize still restores context state. Shutdown releases native views before the driver and GL context. Driver replacement after renderer creation is rejected.

Smoke tests use actual framebuffer readback, input, animation, scrolling, resize, alpha/channel probes and glyph coverage. The fixture dispatches Fill, several filters and FillPhoton. Compilation of all programs does not prove runtime coverage of every shader. Windows x64/NVIDIA is verified locally. Linux x64/macOS arm64 libraries are bundled but need native builds and runtime verification on their platforms.
