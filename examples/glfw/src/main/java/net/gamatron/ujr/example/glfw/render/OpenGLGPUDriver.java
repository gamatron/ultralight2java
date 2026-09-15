package net.gamatron.ujr.example.glfw.render;

import net.gamatron.ujr.api.gpu.UltralightGPUDriver;
import net.gamatron.ujr.api.gpu.GPUCommandLayout;
import org.lwjgl.opengl.GL33C;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import static org.lwjgl.opengl.GL33C.*;
import static net.gamatron.ujr.api.gpu.GPUCommandLayout.*;

/** OpenGL 3.3 Ultralight 1.4.0 driver. Owns a dedicated context; callbacks execute synchronously.
 * The 1.4.0 SDK exposes the fill and fill-path GLSL programs as C++ string headers.
 */
public final class OpenGLGPUDriver implements UltralightGPUDriver, AutoCloseable {
    private final Thread owner = Thread.currentThread();
    private static final class Geometry { int vao, vertices, indices, format; }
    private final Map<Integer, Integer> textures = new HashMap<>(), buffers = new HashMap<>();
    private final Map<Integer, Geometry> geometry = new HashMap<>();
    private final int[] programs = new int[2];
    private boolean closed;
    private long draws, commandLists;
    private final long[] shaderDraws = new long[2];

    public OpenGLGPUDriver() {
        try {
            String[] fragments = {"fill", "fill_path"};
            for (int i = 0; i < programs.length; i++) programs[i] = program(i == 1 ? "vertex_path" : "vertex_quad", fragments[i]);
        } catch (RuntimeException e) { close(); throw e; }
    }
    public long drawCount() { return draws; }
    public int texture(int id) { return require(textures, id, "texture"); }
    private void thread() { if (closed || Thread.currentThread() != owner) throw new IllegalStateException("GPU driver used outside its owning context/thread lifetime"); }
    private static <T> T require(Map<Integer,T> map, int id, String type) {
        T item = map.get(id); if (item == null) throw new IllegalArgumentException("Unknown GPU " + type + " " + id); return item;
    }
    @Override public void beginSynchronize() {
        thread(); glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE); glDisable(GL_FRAMEBUFFER_SRGB);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
    }
    @Override public void endSynchronize() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glBindVertexArray(0); glUseProgram(0);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDisable(GL_SCISSOR_TEST); glDisable(GL_BLEND); glActiveTexture(GL_TEXTURE0);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0); glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        check("GPU synchronize");
    }
    @Override public void createTexture(int id, int w, int h, int stride, int format, ByteBuffer pixels) {
        thread(); if (textures.containsKey(id)) throw new IllegalArgumentException("Duplicate texture ID");
        int texture = glGenTextures(); textures.put(id, texture);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        if (format == 0 && pixels != null) {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_SWIZZLE_R, GL_ZERO);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_SWIZZLE_G, GL_ZERO);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_SWIZZLE_B, GL_ZERO);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_SWIZZLE_A, GL_RED);
        }
        upload(id, w, h, stride, format, pixels);
    }
    private void upload(int id, int w, int h, int stride, int format, ByteBuffer pixels) {
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, texture(id));
        boolean alpha = format == 0 && pixels != null;
        if (format != 0 && format != 1) throw new IllegalArgumentException("Unsupported bitmap format " + format);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, pixels == null ? 0 : stride / (alpha ? 1 : 4));
        glTexImage2D(GL_TEXTURE_2D, 0, alpha ? GL_R8 : GL_RGBA8, w, h, 0,
                alpha ? GL_RED : GL_BGRA, GL_UNSIGNED_BYTE, pixels);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0); glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        check("texture upload");
    }
    @Override public void updateTexture(int id, int w, int h, int stride, int format, ByteBuffer pixels) { thread(); upload(id, w, h, stride, format, pixels); }
    @Override public void destroyTexture(int id) { thread(); Integer handle = textures.remove(id); if (handle != null) glDeleteTextures(handle); }
    @Override public void createRenderBuffer(int id, int textureId, int width, int height) {
        thread(); if (buffers.containsKey(id)) throw new IllegalArgumentException("Duplicate render buffer ID");
        int fbo = glGenFramebuffers(); buffers.put(id, fbo);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture(textureId), 0);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("Incomplete GPU framebuffer");
    }
    @Override public void destroyRenderBuffer(int id) { thread(); Integer handle = buffers.remove(id); if (handle != null) glDeleteFramebuffers(handle); }
    @Override public void createGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices) {
        thread(); if (geometry.containsKey(id)) throw new IllegalArgumentException("Duplicate geometry ID");
        Geometry g = new Geometry(); g.vao = glGenVertexArrays(); g.vertices = glGenBuffers(); g.indices = glGenBuffers();
        g.format = format; geometry.put(id,g); updateGeometry(id,format,vertices,indices);
    }
    @Override public void updateGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices) {
        thread(); Geometry g = require(geometry,id,"geometry");
        if (format != g.format || (format != 0 && format != 1)) throw new IllegalArgumentException("Unexpected vertex format");
        int stride = format == 0 ? 20 : 140;
        if (vertices.remaining() % stride != 0 || indices.remaining() % 4 != 0) throw new IllegalArgumentException("Misaligned GPU geometry");
        glBindVertexArray(g.vao); glBindBuffer(GL_ARRAY_BUFFER,g.vertices); glBufferData(GL_ARRAY_BUFFER,vertices,GL_DYNAMIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,g.indices); glBufferData(GL_ELEMENT_ARRAY_BUFFER,indices,GL_DYNAMIC_DRAW);
        attribute(0,2,GL_FLOAT,false,stride,0); attribute(1,4,GL_UNSIGNED_BYTE,true,stride,8);
        attribute(2,2,GL_FLOAT,false,stride,12);
        if (format == 1) {
            attribute(3,2,GL_FLOAT,false,stride,20);
            for (int i=0;i<7;i++) attribute(4+i,4,GL_FLOAT,false,stride,28+i*16);
        }
        check("geometry upload");
    }
    private static void attribute(int index,int size,int type,boolean normalized,int stride,int offset) {
        glEnableVertexAttribArray(index); glVertexAttribPointer(index,size,type,normalized,stride,offset);
    }
    @Override public void destroyGeometry(int id) {
        thread(); Geometry g=geometry.remove(id); if(g!=null) { glDeleteVertexArrays(g.vao);glDeleteBuffers(g.vertices);glDeleteBuffers(g.indices); }
    }
    @Override public void updateCommandList(ByteBuffer borrowed) {
        thread(); ByteBuffer b = borrowed.duplicate().order(ByteOrder.nativeOrder());
        if (b.remaining() % SIZE != 0) throw new IllegalArgumentException("Invalid command list size");
        commandLists++;
        for(int c=0;c<b.limit();c+=SIZE) {
            int rb=b.getInt(c+RENDER_BUFFER);
            glBindFramebuffer(GL_FRAMEBUFFER, require(buffers,rb,"render buffer"));
            if(b.get(c+TYPE)==0) { glDisable(GL_SCISSOR_TEST);glClearColor(0,0,0,0);glClear(GL_COLOR_BUFFER_BIT); continue; }
            if(b.get(c+TYPE)!=1) throw new IllegalArgumentException("Unknown GPU command");
            int shader=Byte.toUnsignedInt(b.get(c+SHADER));
            if(shader>=programs.length) throw new IllegalArgumentException("Unknown GPU shader " + shader);
            glViewport(0,0,b.getInt(c+WIDTH),b.getInt(c+HEIGHT));
            if(b.get(c+BLEND)!=0) {glEnable(GL_BLEND);glBlendEquation(GL_FUNC_ADD);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);} else glDisable(GL_BLEND);
            if(b.get(c+SCISSOR)!=0) {
                glEnable(GL_SCISSOR_TEST); int r=c+SCISSOR_RECT;
                glScissor(b.getInt(r),b.getInt(r+4),b.getInt(r+8)-b.getInt(r),b.getInt(r+12)-b.getInt(r+4));
            } else glDisable(GL_SCISSOR_TEST);
            for(int i=0;i<3;i++) { int tex=b.getInt(c+TEXTURE_1+i*4);glActiveTexture(GL_TEXTURE0+i);glBindTexture(GL_TEXTURE_2D,tex==0?0:texture(tex)); }
            glUseProgram(programs[shader]);
            uploadUniforms(b, c);
            Geometry g=require(geometry,b.getInt(c+GEOMETRY),"geometry");glBindVertexArray(g.vao);
            glDrawElements(GL_TRIANGLES,b.getInt(c+INDEX_COUNT),GL_UNSIGNED_INT,Integer.toUnsignedLong(b.getInt(c+INDEX_OFFSET))*4);
            draws++;shaderDraws[shader]++;check("draw shader " + shader);
        }
    }
    private void uploadUniforms(ByteBuffer b, int c) {
        int p = programs[Byte.toUnsignedInt(b.get(c + SHADER))];
        int width = b.getInt(c + WIDTH), height = b.getInt(c + HEIGHT);
        glUniform4f(glGetUniformLocation(p, "State"), 0, width, height, 1);
        glUniformMatrix4fv(glGetUniformLocation(p, "Transform"), false, floats(b, c + TRANSFORM, 64));
        glUniform4fv(glGetUniformLocation(p, "Scalar4"), floats(b, c + SCALARS, 32));
        glUniform4fv(glGetUniformLocation(p, "Vector"), floats(b, c + VECTORS, 128));
        glUniform1ui(glGetUniformLocation(p, "ClipSize"), Byte.toUnsignedInt(b.get(c + CLIP_SIZE)));
        glUniformMatrix4fv(glGetUniformLocation(p, "Clip"), false, floats(b, c + CLIPS, 512));
    }
    private static FloatBuffer floats(ByteBuffer source, int offset, int length) {
        ByteBuffer bytes = source.duplicate().order(ByteOrder.nativeOrder());
        bytes.position(offset).limit(offset + length);
        return bytes.slice().order(ByteOrder.nativeOrder()).asFloatBuffer();
    }
    private static String source(String name, boolean vertex) {
        String resource;
        switch (name) {
            case "vertex_path": resource = "shader_v2f_c4f_t2f_vert.h"; break;
            case "vertex_quad": resource = "shader_v2f_c4f_t2f_t2f_d28f_vert.h"; break;
            case "fill": resource = "shader_fill_frag.h"; break;
            case "fill_path": resource = "shader_fill_path_frag.h"; break;
            default: throw new IllegalArgumentException("Unknown SDK shader " + name);
        }
        InputStream shaderStream = OpenGLGPUDriver.class.getResourceAsStream("/ultralight-shaders/" + resource);
        if (shaderStream == null) {
            shaderStream = OpenGLGPUDriver.class.getResourceAsStream("/ultralight-shaders/" + name + ".glsl");
        }
        try (InputStream in = shaderStream) {
            if(in==null)throw new IllegalStateException("Missing SDK shader " + name);
            String s=new String(in.readAllBytes(),StandardCharsets.UTF_8);
            if (s.contains("R\"(")) {
                int begin = s.indexOf("R\"(") + 3, end = s.lastIndexOf(")\"");
                s = s.substring(begin, end);
            }
            // DXC's stage prefixes differ; GLSL 330 links varyings by name.
            return vertex?s.replace("out_var_","vary_"):s.replace("in_var_","vary_");
        } catch(IOException e){throw new IllegalStateException(e);}
    }
    private static int shader(String name,boolean vertex) {
        int s=glCreateShader(vertex?GL_VERTEX_SHADER:GL_FRAGMENT_SHADER);glShaderSource(s,source(name,vertex));glCompileShader(s);
        if(glGetShaderi(s,GL_COMPILE_STATUS)==GL_FALSE){String log=glGetShaderInfoLog(s);glDeleteShader(s);throw new IllegalStateException(name+": "+log);}return s;
    }
    private static int program(String vertex,String fragment) {
        int v=shader(vertex,true), f=0,p=0;
        try {
            f=shader(fragment,false);p=glCreateProgram();
            if (vertex.equals("vertex_path")) {
                glBindAttribLocation(p,0,"in_Position"); glBindAttribLocation(p,1,"in_Color"); glBindAttribLocation(p,2,"in_TexCoord");
            } else {
                glBindAttribLocation(p,0,"in_Position"); glBindAttribLocation(p,1,"in_Color"); glBindAttribLocation(p,2,"in_TexCoord");
                glBindAttribLocation(p,3,"in_ObjCoord");
                for (int i=0;i<7;i++) glBindAttribLocation(p,4+i,"in_Data"+i);
            }
            glBindFragDataLocation(p,0,"out_Color"); glAttachShader(p,v);glAttachShader(p,f);glLinkProgram(p);
            if(glGetProgrami(p,GL_LINK_STATUS)==GL_FALSE)throw new IllegalStateException(fragment+": "+glGetProgramInfoLog(p));
            glUseProgram(p);
            for(int i=1;i<=3;i++){int uniform=glGetUniformLocation(p,"Texture"+i);if(uniform>=0)glUniform1i(uniform,i-1);}
            return p;
        } catch(RuntimeException e){if(p!=0)glDeleteProgram(p);throw e;}
        finally{glDeleteShader(v);if(f!=0)glDeleteShader(f);}
    }
    private static void check(String action) {int error=glGetError();if(error!=GL_NO_ERROR)throw new IllegalStateException(action+": OpenGL error "+error);}
    @Override public void close() {
        if(closed)return;
        for(int id:new ArrayList<>(geometry.keySet()))destroyGeometry(id);
        for(int id:new ArrayList<>(buffers.keySet()))destroyRenderBuffer(id);
        for(int id:new ArrayList<>(textures.keySet()))destroyTexture(id);
        for(int p:programs)if(p!=0)glDeleteProgram(p);
        closed=true;
        System.out.println("GPU driver: " + draws + " draw calls in " + commandLists + " command lists, shader draws " + Arrays.toString(shaderDraws) + "; resources released");
    }
}
