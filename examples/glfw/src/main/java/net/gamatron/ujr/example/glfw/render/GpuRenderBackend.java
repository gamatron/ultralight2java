package net.gamatron.ujr.example.glfw.render;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.gpu.UltralightRenderTarget;
import net.gamatron.ujr.example.glfw.shaders.WebDrawParameters;
import static org.lwjgl.opengl.GL33C.*;

/** Presents the GPU-rendered texture directly, without locking or uploading a view bitmap. */
public final class GpuRenderBackend implements RenderBackend {
    private final OpenGLGPUDriver driver;
    private WebDrawParameters draw;
    public GpuRenderBackend(OpenGLGPUDriver driver) { this.driver=driver; }
    @Override public void initialize() { if(draw==null)draw=new WebDrawParameters(); }
    @Override public void resize(UltralightView view,int w,int h) { if(w>0&&h>0)view.resize(w,h); }
    @Override public void render(UltralightView view,int w,int h) {
        UltralightRenderTarget target=view.renderTarget();
        glBindFramebuffer(GL_FRAMEBUFFER,0);glViewport(0,0,w,h);glDisable(GL_SCISSOR_TEST);
        glClearColor(0.055f,0.075f,0.12f,1);glClear(GL_COLOR_BUFFER_BIT);
        if(target.empty)return;
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,driver.texture(target.textureId));
        glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        draw.activateShaderProgram();draw.setUniforms(0,target.u0,target.v0,target.u1,target.v1);
        glDrawArrays(GL_TRIANGLES,0,6);glDisable(GL_BLEND);
        int error=glGetError();if(error!=GL_NO_ERROR)throw new IllegalStateException("GPU presentation error "+error);
    }
    @Override public void close() {if(draw!=null){draw.close();draw=null;}}
}
