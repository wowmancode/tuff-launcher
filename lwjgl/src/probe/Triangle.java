import java.nio.file.Files;
import java.nio.file.Path;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.glfw.GLFW.*;

public final class Triangle {
    private static int shader(int type, String source) {
        int handle = glCreateShader(type);
        glShaderSource(handle, source);
        glCompileShader(handle);
        if (glGetShaderi(handle, GL_COMPILE_STATUS) == GL_FALSE)
            throw new IllegalStateException(glGetShaderInfoLog(handle));
        return handle;
    }

    private static int program() {
        int program = glCreateProgram();
        glAttachShader(program, shader(GL_VERTEX_SHADER, """
            #version 330 core
            uniform vec2 offset;
            uniform float aspect;
            out vec3 tint;
            void main() {
                vec2 pos[3] = vec2[3](vec2(0, .32), vec2(-.32, -.24), vec2(.32, -.24));
                vec3 colors[3] = vec3[3](vec3(.72,1,.44), vec3(.1,.78,.62), vec3(.1,.49,.93));
                tint = colors[gl_VertexID];
                gl_Position = vec4(pos[gl_VertexID] * vec2(aspect, 1) + offset, 0, 1);
            }
            """));
        glAttachShader(program, shader(GL_FRAGMENT_SHADER, """
            #version 330 core
            in vec3 tint;
            out vec4 pixel;
            void main() { pixel = vec4(tint, 1); }
            """));
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE)
            throw new IllegalStateException(glGetProgramInfoLog(program));
        return program;
    }

    public static void main(String[] args) throws Exception {
        String version = "OpenJDK " + System.getProperty("java.version");
        System.out.println(version);
        Path status = Path.of(args[2]);
        Files.writeString(status, version);
        try {
            int width = Integer.parseInt(args[0]), height = Integer.parseInt(args[1]);
            if (!glfwInit()) throw new IllegalStateException("GLFW initialization");
            long win = glfwCreateWindow(width, height, "Tuff", 0, 0);
            if (win == 0) throw new IllegalStateException("EGL context");
            glfwMakeContextCurrent(win);
            GL.createCapabilities();
            glfwSwapInterval(1);
            glViewport(0, 0, width, height);
            glClearColor(.035f, .08f, .10f, 1);
            int program = program();
            glUseProgram(program);
            glBindVertexArray(glGenVertexArrays());
            glUniform1f(glGetUniformLocation(program, "aspect"), (float)height / width);
            int offset = glGetUniformLocation(program, "offset");
            double[] x = {width / 2.0}, y = {height / 2.0};
            glfwSetCursorPosCallback(win, (window, px, py) -> { x[0] = px; y[0] = py; });
            float cx = 0, cy = 0;
            boolean first = true;
            while (!glfwWindowShouldClose(win)) {
                glfwPollEvents();
                if (!first) {
                    cx = (float)(2*x[0]/width - 1);
                    cy = (float)(1 - 2*y[0]/height);
                }
                glClear(GL_COLOR_BUFFER_BIT);
                glUniform2f(offset, cx, cy);
                glDrawArrays(GL_TRIANGLES, 0, 3);
                if (first) {
                    var sample = org.lwjgl.BufferUtils.createByteBuffer(4);
                    glReadPixels(width / 2, height / 2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, sample);
                    if ((sample.get(1) & 255) < 100)
                        throw new IllegalStateException("Triangle center pixel missing");
                }
                if (glGetError() != GL_NO_ERROR) throw new IllegalStateException("GL draw");
                glfwSwapBuffers(win);
                if (first) {
                    Files.writeString(status, version + " / " + glGetString(GL_RENDERER));
                    first = false;
                }
            }
        } catch (Throwable failure) {
            Files.writeString(status, version + " / " + failure.getClass().getSimpleName()
                + " " + failure.getMessage());
            throw failure;
        }
    }
}
