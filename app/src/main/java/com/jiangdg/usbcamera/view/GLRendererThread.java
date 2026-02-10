package com.jiangdg.usbcamera.view;


import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;

public class GLRendererThread extends Thread {
    private final String vertexShaderCode =
            "attribute vec4 aPosition;" +
                    "attribute vec2 aTexCoord;" +
                    "varying vec2 vTexCoord;" +
                    "void main() {" +
                    "  gl_Position = aPosition;" +
                    "  vTexCoord = aTexCoord;" +
                    "}";
    private final String fragmentShaderCode =
            "precision mediump float;" +
                    "varying vec2 vTexCoord;" +
                    "uniform sampler2D sTexture;" +
                    "uniform float uBrightness;" + // Offset (-1.0 to 1.0)
                    "uniform float uContrast;" +   // Multiplier (0.0 to 2.0)
                    "void main() {" +
                    "  vec4 color = texture2D(sTexture, vTexCoord);" +
                    "  vec3 contrasted = (color.rgb - 0.5) * uContrast + 0.5;" +
                    "  vec3 brightened = contrasted + uBrightness;" +
                    "  gl_FragColor = vec4(clamp(brightened, 0.0, 1.0), color.a);" +
                    "}";
    private SurfaceTexture surfaceTexture;
    private EGLDisplay eglDisplay;
    private EGLContext eglContext;
    private EGLSurface eglSurface;
    private int program;
    // Default values: Brightness 0 (no change), Contrast 1 (no change)
    public float brightness = 0.0f;
    public float contrast = 1.0f;
    public GLRendererThread(SurfaceTexture st) {
        this.surfaceTexture = st;
    }
    @Override
    public void run() {
        initEGL();
        initGL();
        while (!isInterrupted()) {
            drawFrame();
        }
        releaseEGL();
    }
    private void initEGL() {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] version = new int[2];
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1);
        int[] configAttribs = {
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE
        };
        EGLConfig[] configs = new EGLConfig[1];
        int[] numConfigs = new int[1];
        EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0);
        int[] contextAttribs = { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE };
        eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, contextAttribs, 0);
        int[] surfaceAttribs = { EGL14.EGL_NONE };
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], surfaceTexture, surfaceAttribs, 0);
        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext);
    }
    private void initGL() {
        // Compile and link shaders (use GLES20 utilities to build 'program')
        int vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode);
        int fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vertexShader);
        GLES20.glAttachShader(program, fragmentShader);
        GLES20.glLinkProgram(program);
    }
    private void drawFrame() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        GLES20.glUseProgram(program);
        // Get and set uniform locations
        int brightLoc = GLES20.glGetUniformLocation(program, "uBrightness");
        int contrastLoc = GLES20.glGetUniformLocation(program, "uContrast");
        GLES20.glUniform1f(brightLoc, brightness);
        GLES20.glUniform1f(contrastLoc, contrast);
        // Standard draw call for a quad (square) covering the screen
        // ... (Define vertices and glTexCoord arrays) ...
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        EGL14.eglSwapBuffers(eglDisplay, eglSurface);
    }
    // Helper to compile shaders
    private int loadShader(int type, String code) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, code);
        GLES20.glCompileShader(shader);
        return shader;
    }
    private void releaseEGL() {
        EGL14.eglDestroySurface(eglDisplay, eglSurface);
        EGL14.eglDestroyContext(eglDisplay, eglContext);
        EGL14.eglReleaseThread();
        EGL14.eglTerminate(eglDisplay);
    }
}