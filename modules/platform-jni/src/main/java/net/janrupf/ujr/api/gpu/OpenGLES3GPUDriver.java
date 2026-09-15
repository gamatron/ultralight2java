package net.janrupf.ujr.api.gpu;

import static net.janrupf.ujr.api.gpu.GPUCommandLayout.*;
import static org.lwjgl.opengles.GLES30.*;

import java.io.InputStream;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Ultralight 1.4.0 GPU callback executor for a current OpenGL ES 3 context. Install before creating
 * the renderer; all callbacks and close() run on that context's thread.
 */
public final class OpenGLES3GPUDriver implements UltralightGPUDriver, AutoCloseable {
  private static final class G {
    int vao, vb, ib, fmt;
  }

  private final Map<Integer, Integer> tex = new HashMap<>(), fbo = new HashMap<>();
  private final Map<Integer, G> geo = new HashMap<>();
  private final int[] programs = {
    program("shader_v2f_c4f_t2f_t2f_d28f_vert", "shader_fill_frag"),
    program("shader_v2f_c4f_t2f_vert", "shader_fill_path_frag")
  };
  private final Thread owner = Thread.currentThread();
  private boolean closed;
  private long draws;

  public long drawCount() {
    return draws;
  }

  public int texture(int id) {
    return need(tex, id, "texture");
  }

  private void thread() {
    if (closed || Thread.currentThread() != owner)
      throw new IllegalStateException("GLES driver used outside its owning GL thread");
  }

  private static <T> T need(Map<Integer, T> m, int id, String n) {
    T v = m.get(id);
    if (v == null) throw new IllegalArgumentException("Unknown GPU " + n + " " + id);
    return v;
  }

  public void beginSynchronize() {
    thread();
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_CULL_FACE);
    glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
  }

  public void endSynchronize() {
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    glBindVertexArray(0);
    glUseProgram(0);
    glDisable(GL_SCISSOR_TEST);
    glDisable(GL_BLEND);
    glActiveTexture(GL_TEXTURE0);
    glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
    glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
  }

  public void createTexture(int id, int w, int h, int stride, int fmt, ByteBuffer p) {
    thread();
    if (tex.putIfAbsent(id, glGenTextures()) != null)
      throw new IllegalArgumentException("Duplicate texture");
    upload(id, w, h, stride, fmt, p);
  }

  public void updateTexture(int id, int w, int h, int stride, int fmt, ByteBuffer p) {
    thread();
    upload(id, w, h, stride, fmt, p);
  }

  private void upload(int id, int w, int h, int stride, int fmt, ByteBuffer p) {
    boolean a = fmt == 0 && p != null;
    if (fmt != 0 && fmt != 1) throw new IllegalArgumentException("Unsupported bitmap format");
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, texture(id));
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
    glPixelStorei(GL_UNPACK_ROW_LENGTH, p == null ? 0 : stride / (a ? 1 : 4));
    glTexImage2D(
        GL_TEXTURE_2D, 0, a ? GL_R8 : GL_RGBA8, w, h, 0, a ? GL_RED : GL_RGBA, GL_UNSIGNED_BYTE, p);
    glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
    glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
  }

  public void destroyTexture(int id) {
    thread();
    Integer x = tex.remove(id);
    if (x != null) glDeleteTextures(x);
  }

  public void createRenderBuffer(int id, int tid, int w, int h) {
    thread();
    int x = glGenFramebuffers();
    fbo.put(id, x);
    glBindFramebuffer(GL_FRAMEBUFFER, x);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture(tid), 0);
    if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
      throw new IllegalStateException("Incomplete Ultralight FBO");
  }

  public void destroyRenderBuffer(int id) {
    Integer x = fbo.remove(id);
    if (x != null) glDeleteFramebuffers(x);
  }

  public void createGeometry(int id, int fmt, ByteBuffer v, ByteBuffer i) {
    thread();
    G g = new G();
    g.vao = glGenVertexArrays();
    g.vb = glGenBuffers();
    g.ib = glGenBuffers();
    geo.put(id, g);
    updateGeometry(id, fmt, v, i);
  }

  public void updateGeometry(int id, int fmt, ByteBuffer v, ByteBuffer i) {
    thread();
    G g = need(geo, id, "geometry");
    int s = fmt == 0 ? 20 : 140;
    if ((fmt != 0 && fmt != 1) || v.remaining() % s != 0 || i.remaining() % 4 != 0)
      throw new IllegalArgumentException("Invalid geometry");
    g.fmt = fmt;
    glBindVertexArray(g.vao);
    glBindBuffer(GL_ARRAY_BUFFER, g.vb);
    glBufferData(GL_ARRAY_BUFFER, v, GL_DYNAMIC_DRAW);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, g.ib);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER, i, GL_DYNAMIC_DRAW);
    attr(0, 2, GL_FLOAT, false, s, 0);
    attr(1, 4, GL_UNSIGNED_BYTE, true, s, 8);
    attr(2, 2, GL_FLOAT, false, s, 12);
    if (fmt == 1) {
      attr(3, 2, GL_FLOAT, false, s, 20);
      for (int n = 0; n < 7; n++) attr(n + 4, 4, GL_FLOAT, false, s, 28 + n * 16);
    }
  }

  private static void attr(int n, int s, int t, boolean q, int z, int o) {
    glEnableVertexAttribArray(n);
    glVertexAttribPointer(n, s, t, q, z, o);
  }

  public void destroyGeometry(int id) {
    G g = geo.remove(id);
    if (g != null) {
      glDeleteVertexArrays(g.vao);
      glDeleteBuffers(g.vb);
      glDeleteBuffers(g.ib);
    }
  }

  public void updateCommandList(ByteBuffer in) {
    thread();
    ByteBuffer b = in.duplicate().order(ByteOrder.nativeOrder());
    if (b.remaining() % SIZE != 0) throw new IllegalArgumentException("Invalid command list");
    for (int c = b.position(); c < b.limit(); c += SIZE) {
      glBindFramebuffer(GL_FRAMEBUFFER, need(fbo, b.getInt(c + RENDER_BUFFER), "render buffer"));
      if (b.get(c + TYPE) == 0) {
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT);
        continue;
      }
      int sh = Byte.toUnsignedInt(b.get(c + SHADER));
      if (b.get(c + TYPE) != 1 || sh > 1) throw new IllegalArgumentException("Unsupported command");
      glViewport(0, 0, b.getInt(c + WIDTH), b.getInt(c + HEIGHT));
      if (b.get(c + BLEND) != 0) {
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
      } else glDisable(GL_BLEND);
      for (int n = 0; n < 3; n++) {
        int id = b.getInt(c + TEXTURE_1 + n * 4);
        glActiveTexture(GL_TEXTURE0 + n);
        glBindTexture(GL_TEXTURE_2D, id == 0 ? 0 : texture(id));
      }
      int p = programs[sh];
      glUseProgram(p);
      uniforms(p, b, c);
      G g = need(geo, b.getInt(c + GEOMETRY), "geometry");
      glBindVertexArray(g.vao);
      glDrawElements(
          GL_TRIANGLES,
          b.getInt(c + INDEX_COUNT),
          GL_UNSIGNED_INT,
          Integer.toUnsignedLong(b.getInt(c + INDEX_OFFSET)) * 4);
      draws++;
    }
  }

  private static void uniforms(int p, ByteBuffer b, int c) {
    glUniform4f(glGetUniformLocation(p, "State"), 0, b.getInt(c + WIDTH), b.getInt(c + HEIGHT), 1);
    glUniformMatrix4fv(glGetUniformLocation(p, "Transform"), false, f(b, c + TRANSFORM, 64));
    glUniform4fv(glGetUniformLocation(p, "Scalar4"), f(b, c + SCALARS, 32));
    glUniform4fv(glGetUniformLocation(p, "Vector"), f(b, c + VECTORS, 128));
    glUniform1ui(glGetUniformLocation(p, "ClipSize"), Byte.toUnsignedInt(b.get(c + CLIP_SIZE)));
    glUniformMatrix4fv(glGetUniformLocation(p, "Clip"), false, f(b, c + CLIPS, 512));
  }

  private static FloatBuffer f(ByteBuffer b, int o, int n) {
    ByteBuffer x = b.duplicate().order(ByteOrder.nativeOrder());
    x.position(o).limit(o + n);
    return x.slice().order(ByteOrder.nativeOrder()).asFloatBuffer();
  }

  private static String src(String n) {
    String r = n + ".h";
    try (InputStream i = OpenGLES3GPUDriver.class.getResourceAsStream("/ultralight-shaders/" + r)) {
      if (i == null) throw new IllegalStateException("Missing SDK shader " + r);
      String s = new String(i.readAllBytes(), StandardCharsets.UTF_8);
      StringBuilder out = new StringBuilder();
      int at = 0;
      while ((at = s.indexOf("R\"(", at)) >= 0) {
        int begin = at + 3, end = s.indexOf(")\"", begin);
        if (end < 0) throw new IllegalStateException("Unterminated SDK shader " + r);
        out.append(s, begin, end);
        at = end + 2;
      }
      return out.toString()
          .stripLeading()
          .replace("#version 150", "#version 300 es\nprecision highp float;\nprecision highp int;")
          .replace("radius * 2 +", "radius * 2.0 +");
    } catch (Exception e) {
      throw new IllegalStateException("Cannot load " + r, e);
    }
  }

  private static int shader(String n, boolean v) {
    int s = glCreateShader(v ? GL_VERTEX_SHADER : GL_FRAGMENT_SHADER);
    glShaderSource(s, src(n).replace(v ? "out_var_" : "in_var_", "vary_"));
    glCompileShader(s);
    if (glGetShaderi(s, GL_COMPILE_STATUS) == 0)
      throw new IllegalStateException(n + ": " + glGetShaderInfoLog(s));
    return s;
  }

  private static int program(String v, String f) {
    int a = shader(v, true), b = shader(f, false), p = glCreateProgram();
    for (int n = 0; n < 3; n++)
      glBindAttribLocation(p, n, new String[] {"in_Position", "in_Color", "in_TexCoord"}[n]);
    if (v.contains("d28f")) {
      glBindAttribLocation(p, 3, "in_ObjCoord");
      for (int n = 0; n < 7; n++) glBindAttribLocation(p, n + 4, "in_Data" + n);
    }
    glAttachShader(p, a);
    glAttachShader(p, b);
    glLinkProgram(p);
    glDeleteShader(a);
    glDeleteShader(b);
    if (glGetProgrami(p, GL_LINK_STATUS) == 0)
      throw new IllegalStateException(glGetProgramInfoLog(p));
    glUseProgram(p);
    for (int n = 1; n <= 3; n++) {
      int u = glGetUniformLocation(p, "Texture" + n);
      if (u >= 0) glUniform1i(u, n - 1);
    }
    return p;
  }

  public void close() {
    if (closed) return;
    for (int id : new ArrayList<>(geo.keySet())) destroyGeometry(id);
    for (int id : new ArrayList<>(fbo.keySet())) destroyRenderBuffer(id);
    for (int id : new ArrayList<>(tex.keySet())) destroyTexture(id);
    for (int p : programs) glDeleteProgram(p);
    closed = true;
  }
}
