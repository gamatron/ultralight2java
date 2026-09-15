package net.gamatron.ujr.example.glfw.shaders;

import org.lwjgl.opengl.GL33C;

import java.io.IOException;
import java.io.InputStream;

public class WebDrawParameters implements AutoCloseable {
    /**
     * This is a simple triangle which covers the whole screen.
     */
    private static final float[] VERTEX_DATA = {
            -1.0f, -1.0f, 0.0f,
            1.0f, -1.0f, 0.0f,
            -1.0f, 1.0f, 0.0f,

            -1.0f, 1.0f, 0.0f,
            1.0f, 1.0f, 0.0f,
            1.0f, -1.0f, 0.0f
    };

    private final int shaderProgram;
    private final int vertexArray;
    private final int vertexBuffer;

    private final int textureUniform;

    public WebDrawParameters() {
        // Read the vertex and fragment shader sources
        String vertexShaderSource = readShaderSource("web.vert");
        String fragmentShaderSource = readShaderSource("web.frag");

        // Compile both shaders
        int vertexShader = compileShader(vertexShaderSource, GL33C.GL_VERTEX_SHADER);
        int fragmentShader = compileShader(fragmentShaderSource, GL33C.GL_FRAGMENT_SHADER);

        // Link the shaders into a program
        int program = GL33C.glCreateProgram();
        GL33C.glAttachShader(program, vertexShader);
        GL33C.glAttachShader(program, fragmentShader);
        GL33C.glLinkProgram(program);

        // We can delete the shader objects after linking
        GL33C.glDeleteShader(vertexShader);
        GL33C.glDeleteShader(fragmentShader);

        // Make sure the program has linked successfully
        int status = GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS);
        if (status == GL33C.GL_FALSE) {
            String infoLog = GL33C.glGetProgramInfoLog(program);
            throw new RuntimeException("Could not link program: " + infoLog);
        }

        this.shaderProgram = program;

        this.textureUniform = GL33C.glGetUniformLocation(shaderProgram, "Texture");

        // We need a vertex array object
        this.vertexArray = GL33C.glGenVertexArrays();

        // We also need a buffer which contains our vertex coordinates
        this.vertexBuffer = GL33C.glGenBuffers();

        // Bind the buffer, the vertex data is always the same for our case
        GL33C.glBindVertexArray(vertexArray);
        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vertexBuffer);
        GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, VERTEX_DATA, GL33C.GL_STATIC_DRAW);
    }

    public void activateShaderProgram() {
        GL33C.glBindVertexArray(vertexArray);
        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vertexBuffer);
        // Set the vertex data as the first vertex attribute
        GL33C.glVertexAttribPointer(0, 3, GL33C.GL_FLOAT, false, 3 * Float.BYTES, 0);
        GL33C.glEnableVertexAttribArray(0);

        // Use the shader program
        GL33C.glUseProgram(shaderProgram);
        GL33C.glBindVertexArray(vertexArray);
    }

    public void setUniforms(int texture) { setUniforms(texture, 0, 0, 1, 1); }

    public void setUniforms(int texture, float u0, float v0, float u1, float v1) {
        GL33C.glUniform1i(textureUniform, texture);
        GL33C.glUniform4f(GL33C.glGetUniformLocation(shaderProgram, "UVRect"), u0, v0, u1, v1);
    }

    public int getShaderProgram() {
        return shaderProgram;
    }

    @Override
    public void close() {
        GL33C.glDeleteBuffers(vertexBuffer);
        GL33C.glDeleteVertexArrays(vertexArray);
        GL33C.glDeleteProgram(shaderProgram);
    }

    private static int compileShader(String source, int type) {
        int shader = GL33C.glCreateShader(type);
        GL33C.glShaderSource(shader, source);
        GL33C.glCompileShader(shader);

        int status = GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS);

        if (status == GL33C.GL_FALSE) {
            String infoLog = GL33C.glGetShaderInfoLog(shader);
            throw new RuntimeException("Could not compile shader: " + infoLog);
        }

        return shader;
    }

    private static String readShaderSource(String name) {
        try (InputStream inputStream = WebDrawParameters.class.getResourceAsStream("/shaders/" + name)) {
            if (inputStream == null) {
                throw new RuntimeException("Could not find shader source " + name);
            }

            byte[] buffer = new byte[1024];
            StringBuilder stringBuilder = new StringBuilder();
            int read;

            while ((read = inputStream.read(buffer)) != -1) {
                stringBuilder.append(new String(buffer, 0, read));
            }

            return stringBuilder.toString();
        } catch (IOException e) {
            throw new RuntimeException("Could not read shader source " + name, e);
        }
    }
}
