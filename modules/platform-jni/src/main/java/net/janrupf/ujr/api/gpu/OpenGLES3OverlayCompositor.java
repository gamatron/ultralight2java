package net.janrupf.ujr.api.gpu;

import static org.lwjgl.opengles.GLES30.*;

import java.nio.ByteBuffer;
import net.janrupf.ujr.api.surface.UltralightSurface;
import net.janrupf.ujr.api.util.UltralightBuffer;

/** GLES 3 premultiplied-alpha presenter for a CPU Ultralight surface or a GPU driver texture. */
public final class OpenGLES3OverlayCompositor implements AutoCloseable {
  private final int program, vao, vbo;
  private int cpuTexture, width, height;

  public OpenGLES3OverlayCompositor() {
    int
        v =
            shader(
                GL_VERTEX_SHADER,
                "#version 300 es\n"
                    + "layout(location=0)in vec2 p;out vec2 uv;void"
                    + " main(){uv=(p+1.)*.5;gl_Position=vec4(p,0,1);}"),
        f =
            shader(
                GL_FRAGMENT_SHADER,
                "#version 300 es\n"
                    + "precision highp float;in vec2 uv;uniform sampler2D page;uniform vec4"
                    + " pageUv;out vec4 color;void"
                    + " main(){color=texture(page,mix(pageUv.xy,pageUv.zw,uv));}");
    program = glCreateProgram();
    glAttachShader(program, v);
    glAttachShader(program, f);
    glLinkProgram(program);
    glDeleteShader(v);
    glDeleteShader(f);
    if (glGetProgrami(program, GL_LINK_STATUS) == 0)
      throw new IllegalStateException(glGetProgramInfoLog(program));
    vao = glGenVertexArrays();
    vbo = glGenBuffers();
    glBindVertexArray(vao);
    glBindBuffer(GL_ARRAY_BUFFER, vbo);
    glBufferData(
        GL_ARRAY_BUFFER, new float[] {-1, -1, 1, -1, -1, 1, -1, 1, 1, -1, 1, 1}, GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, false, 8, 0);
  }

  private static int shader(int t, String s) {
    int x = glCreateShader(t);
    glShaderSource(x, s);
    glCompileShader(x);
    if (glGetShaderi(x, GL_COMPILE_STATUS) == 0)
      throw new IllegalStateException(glGetShaderInfoLog(x));
    return x;
  }

  public int uploadDirty(UltralightSurface surface) {
    int newWidth = Math.toIntExact(surface.width());
    int newHeight = Math.toIntExact(surface.height());
    glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
    if (cpuTexture == 0 || width != newWidth || height != newHeight) {
      if (cpuTexture == 0) cpuTexture = glGenTextures();
      width = newWidth;
      height = newHeight;
      glBindTexture(GL_TEXTURE_2D, cpuTexture);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
      glTexImage2D(
          GL_TEXTURE_2D,
          0,
          GL_RGBA8,
          width,
          height,
          0,
          GL_RGBA,
          GL_UNSIGNED_BYTE,
          (ByteBuffer) null);
    }

    var dirty = surface.dirtyBounds();
    if (!dirty.isEmpty())
      try (UltralightBuffer lock = surface.lockPixels()) {
        ByteBuffer source = lock.asByteBuffer().duplicate();
        int dirtyWidth = dirty.width();
        int dirtyHeight = dirty.height();
        ByteBuffer rgba = ByteBuffer.allocateDirect(dirtyWidth * dirtyHeight * 4);
        long rowBytes = surface.rowBytes();
        for (int y = 0; y < dirtyHeight; y++) {
          int row = Math.toIntExact((dirty.getTop() + (long) y) * rowBytes + dirty.getLeft() * 4L);
          for (int x = 0; x < dirtyWidth; x++) {
            int pixel = row + x * 4;
            rgba.put(source.get(pixel + 2))
                .put(source.get(pixel + 1))
                .put(source.get(pixel))
                .put(source.get(pixel + 3));
          }
        }
        rgba.flip();
        glBindTexture(GL_TEXTURE_2D, cpuTexture);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glTexSubImage2D(
            GL_TEXTURE_2D,
            0,
            dirty.getLeft(),
            dirty.getTop(),
            dirtyWidth,
            dirtyHeight,
            GL_RGBA,
            GL_UNSIGNED_BYTE,
            rgba);
      } finally {
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        surface.clearDirtyBounds();
      }
    return cpuTexture;
  }

  public void draw(int texture, float u0, float v0, float u1, float v1) {
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_CULL_FACE);
    glDisable(GL_SCISSOR_TEST);
    glEnable(GL_BLEND);
    glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, texture);
    glUseProgram(program);
    glUniform1i(glGetUniformLocation(program, "page"), 0);
    glUniform4f(glGetUniformLocation(program, "pageUv"), u0, v0, u1, v1);
    glBindVertexArray(vao);
    glDrawArrays(GL_TRIANGLES, 0, 6);
    glDisable(GL_BLEND);
  }

  public void close() {
    if (cpuTexture != 0) glDeleteTextures(cpuTexture);
    glDeleteBuffers(vbo);
    glDeleteVertexArrays(vao);
    glDeleteProgram(program);
  }
}
