# GPU driver implementation

The library exposes Ultralight 1.4.1 GPU callbacks in Java; the example implements them with LWJGL 3.4.2 desktop OpenGL 3.3. The CPU backend remains usable independently.

## Frame flow

1. Create the GL context and `OpenGLGPUDriver`; install it on `UltralightPlatform` before creating the renderer.
2. Create a view with `accelerated(true)`. Its CPU surface is null.
3. Process events and `renderer.update()`. Before presenting each frame call `refreshDisplay(0)` and `render()` with the driver's context current.
4. JNI forwards texture, geometry and render-buffer changes. It allocates independent nonzero IDs for each resource namespace.
5. `updateCommandList` executes the commands synchronously in the example. The native adapter copies commands and applies the SDK orthographic projection with `flip_y=true` to each transform.
6. `view.renderTarget()` supplies the driver texture ID, padded storage size and UV rectangle. `GpuRenderBackend` composites that texture in the GLFW window's shared context.

The driver owns a dedicated root context. Its VAOs/FBOs belong to that context; the visible window shares textures and creates its own presentation VAO. This example is not a transparent save/restore adapter for an arbitrary application's existing GL state. For game integration, either use a dedicated shared context or add state preservation for your host renderer.

## Data contract

Texture and geometry buffers are borrowed only for the callback duration. The example immediately uploads them with `glTexImage2D` / `glBufferData`. Any asynchronous implementation must deep-copy data before returning. The command buffer is likewise borrowed; the example consumes it immediately.

`GPUCommandLayout` documents the packed **826-byte** Ultralight 1.4.1 command layout, native byte order. JNI static assertions verify command/state sizes, important offsets, vertex layouts and the **42-byte** render-target layout. This is explicitly a 1.4.1 wire format, not a promise of compatibility with future SDK headers.

A8 textures use R8 storage with alpha swizzling; image textures use BGRA uploads into RGBA8. The UBO reproduces the SDK's 800-byte std140 block. Quad vertices use 140 bytes and path vertices 20 bytes; indices are uint32. Premultiplied alpha, scissor rectangles, clip matrices, padded texture UVs and all five shader types are implemented. MSAA is not implemented.

The supplied SDK GLSL sources are copied at build time from `sdk/shaders/generated/temp`. Vertex output / fragment input prefixes are normalized during compilation because GLSL 330 matches varying names. Projection, swizzling and uniform behavior were checked against the [official AppCore OpenGL driver](https://github.com/ultralight-ux/AppCore/blob/master/src/linux/gl/GPUDriverGL.cpp), while struct definitions and shaders come from the **local 1.4.1 SDK**, not newer upstream headers.

## Failures and cleanup

Java exceptions in GPU callbacks are retained as global JNI references, cleared while returning through SDK code, then rethrown to Java after Render/RenderOnly. The driver stops accepting more resource commands after the first failure; EndSynchronize still runs to restore its context state. The failure integration test verifies this with the real SDK.

At environment shutdown, view/bitmap/JS references are disposed before the renderer and platform adapters. The OpenGL driver stays alive until this completes, then deletes any remaining GL objects. Driver replacement after renderer creation is rejected.

## Verified limits

The actual GPU HTML test checks a nonempty GPU target, null CPU view surface, GL readback, interactions, resizing, animation, SVG and CSS effects. It produces real DrawGeometry calls (not a CPU full-view texture upload). All shader types compile, while observed SDK dispatch for this fixture uses Fill/FillPath; native SDK processing of individual effects is under Ultralight's control. No claim is made that DOM/layout/JavaScript or every internal SDK operation is GPU-only.

Tested on Windows x64 / NVIDIA; other GPUs, platforms, MSAA, WebGL and every possible HTML/CSS feature have not been exhaustively validated.
