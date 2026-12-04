// Pacific 360 — native half. A VrApi application (NativeActivity) that renders its OWN 360 sky and one floating panel,
// and points at it with the Go controller (or the head, if no controller). The panel bitmap comes from Java (HostActivity).
//
// Honest scope: this is NOT transparent over Meta's Home and does not embed other apps. See docs/modules/HOST360.md.
// VrApi headers: Oculus Mobile SDK (kept outside the repository).
#include <android/log.h>
#include <android/bitmap.h>
#include <android_native_app_glue.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <math.h>
#include <string.h>
#include <unistd.h>
#include <sys/syscall.h>

#include "VrApi.h"
#include "VrApi_Helpers.h"
#include "VrApi_Input.h"
#include "VrApi_SystemUtils.h"

#define TAG "Pacific360"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static const int PANEL_W = 2560, PANEL_H = 1440;
static const float PANEL_Z = -2.3f, PANEL_WIDTH = 2.6f, PANEL_HEIGHT = PANEL_WIDTH * PANEL_H / PANEL_W;

// ---------------------------------------------------------------- tiny vector math
struct V3 { float x, y, z; };
static V3 operator+(V3 a, V3 b) { return {a.x + b.x, a.y + b.y, a.z + b.z}; }
static V3 operator*(V3 a, float s) { return {a.x * s, a.y * s, a.z * s}; }
static float dot(V3 a, V3 b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
static V3 cross(V3 a, V3 b) { return {a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x}; }
// rotate v by unit quaternion q
static V3 rotate(const ovrQuatf &q, V3 v) {
    V3 u = {q.x, q.y, q.z};
    V3 t = cross(u, v) * 2.0f;
    return v + t * q.w + cross(u, t);
}

// ---------------------------------------------------------------- GL helpers
static GLuint compile(GLenum type, const char *src) {
    GLuint s = glCreateShader(type);
    glShaderSource(s, 1, &src, nullptr);
    glCompileShader(s);
    GLint ok = 0; glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) { char log[512]; glGetShaderInfoLog(s, sizeof log, nullptr, log); LOGE("shader error: %s", log); }
    return s;
}
static GLuint program(const char *vs, const char *fs) {
    GLuint p = glCreateProgram();
    glAttachShader(p, compile(GL_VERTEX_SHADER, vs));
    glAttachShader(p, compile(GL_FRAGMENT_SHADER, fs));
    glLinkProgram(p);
    GLint ok = 0; glGetProgramiv(p, GL_LINK_STATUS, &ok);
    if (!ok) { char log[512]; glGetProgramInfoLog(p, sizeof log, nullptr, log); LOGE("link error: %s", log); }
    return p;
}

static const char *SKY_VS = "#version 300 es\nuniform mat4 Mvp; in vec3 pos; out vec3 dir;\nvoid main(){ dir = pos; gl_Position = Mvp * vec4(pos,1.0); }\n";
static const char *SKY_FS =
    "#version 300 es\nprecision mediump float; in vec3 dir; out vec4 outColor;\n"
    "float hash(vec3 p){ p = fract(p*0.3183099+0.1); p *= 17.0; return fract(p.x*p.y*p.z*(p.x+p.y+p.z)); }\n"
    "void main(){\n"
    "  vec3 d = normalize(dir); float h = d.y;\n"
    "  vec3 top = vec3(0.02,0.03,0.12), mid = vec3(0.07,0.15,0.42), hor = vec3(0.98,0.58,0.30), low = vec3(0.01,0.02,0.06);\n"
    "  vec3 c = h > 0.0 ? mix(hor, mix(mid, top, smoothstep(0.15,0.85,h)), smoothstep(0.0,0.30,h)) : mix(hor*0.35, low, smoothstep(0.0,-0.45,h));\n"
    "  vec3 sun = normalize(vec3(0.35,0.06,-1.0)); float g = max(dot(d,sun),0.0);\n"
    "  c += vec3(1.0,0.62,0.30)*pow(g,48.0)*0.9 + vec3(1.0,0.8,0.5)*pow(g,900.0)*2.0;\n"
    "  if (h > 0.08) { vec3 cell = floor(d*170.0); float s = hash(cell); if (s > 0.9965) c += vec3(0.9)*smoothstep(0.08,0.35,h); }\n"
    "  outColor = vec4(c,1.0);\n}\n";
static const char *QUAD_VS = "#version 300 es\nuniform mat4 Mvp; in vec3 pos; in vec2 uv; out vec2 vUv;\nvoid main(){ vUv = uv; gl_Position = Mvp * vec4(pos,1.0); }\n";
static const char *PANEL_FS = "#version 300 es\nprecision mediump float; uniform sampler2D tex; in vec2 vUv; out vec4 outColor;\nvoid main(){ outColor = texture(tex, vUv); }\n";
static const char *DOT_FS =
    "#version 300 es\nprecision mediump float; in vec2 vUv; out vec4 outColor;\n"
    "void main(){ float r = length(vUv-0.5)*2.0; if (r>1.0) discard; float ring = smoothstep(0.55,0.65,r); outColor = vec4(mix(vec3(1.0),vec3(0.36,0.78,1.0),ring), 1.0); }\n";

// ---------------------------------------------------------------- app state
struct Eye { ovrTextureSwapChain *chain = nullptr; int length = 0; GLuint *fbo = nullptr; };

struct App {
    EGLDisplay display = EGL_NO_DISPLAY; EGLContext context = EGL_NO_CONTEXT; EGLSurface pbuffer = EGL_NO_SURFACE;
    ovrJava java{}; ovrMobile *ovr = nullptr;
    bool resumed = false; ANativeWindow *window = nullptr;
    int eyeW = 0, eyeH = 0; Eye eye[2];
    GLuint skyProg = 0, panelProg = 0, dotProg = 0, panelTex = 0, quadVbo = 0, cubeVbo = 0;
    long long frame = 0;
    ovrDeviceID remoteId = 0xFFFFFFFF; uint32_t prevButtons = 0;
    int hover = -2, lastHoverSent = -2;
    jmethodID mRequest = nullptr, mTake = nullptr, mTileAt = nullptr, mActivate = nullptr;
} G;

static bool initEgl() {
    G.display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    eglInitialize(G.display, nullptr, nullptr);
    const EGLint cfgAttr[] = {EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_DEPTH_SIZE, 0,
                              EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR, EGL_SURFACE_TYPE, EGL_WINDOW_BIT | EGL_PBUFFER_BIT, EGL_NONE};
    EGLConfig cfg; EGLint n = 0;
    if (!eglChooseConfig(G.display, cfgAttr, &cfg, 1, &n) || n < 1) { LOGE("no EGL config"); return false; }
    const EGLint ctxAttr[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
    G.context = eglCreateContext(G.display, cfg, EGL_NO_CONTEXT, ctxAttr);
    const EGLint pbAttr[] = {EGL_WIDTH, 16, EGL_HEIGHT, 16, EGL_NONE};
    G.pbuffer = eglCreatePbufferSurface(G.display, cfg, pbAttr);
    if (G.context == EGL_NO_CONTEXT || G.pbuffer == EGL_NO_SURFACE) { LOGE("EGL context/surface failed 0x%x", eglGetError()); return false; }
    return eglMakeCurrent(G.display, G.pbuffer, G.pbuffer, G.context) == EGL_TRUE;
}

static void initGl() {
    G.skyProg = program(SKY_VS, SKY_FS);
    G.panelProg = program(QUAD_VS, PANEL_FS);
    G.dotProg = program(QUAD_VS, DOT_FS);
    // unit quad: pos(3) uv(2); uv.y = 0 at the TOP so bitmap row 0 is the top row
    const float q[] = {-0.5f, 0.5f, 0, 0, 0,  -0.5f, -0.5f, 0, 0, 1,  0.5f, 0.5f, 0, 1, 0,  0.5f, -0.5f, 0, 1, 1};
    glGenBuffers(1, &G.quadVbo); glBindBuffer(GL_ARRAY_BUFFER, G.quadVbo); glBufferData(GL_ARRAY_BUFFER, sizeof q, q, GL_STATIC_DRAW);
    // cube of side 20 around the head, drawn without translation
    const float s = 10.f;
    const float c[] = {-s,-s,-s, s,-s,-s, s,s,-s,  -s,-s,-s, s,s,-s, -s,s,-s,   -s,-s,s, s,s,s, s,-s,s,  -s,-s,s, -s,s,s, s,s,s,
                       -s,-s,-s, -s,s,-s, -s,s,s,  -s,-s,-s, -s,s,s, -s,-s,s,   s,-s,-s, s,s,s, s,s,-s,  s,-s,-s, s,-s,s, s,s,s,
                       -s,s,-s, s,s,-s, s,s,s,  -s,s,-s, s,s,s, -s,s,s,   -s,-s,-s, s,-s,s, s,-s,-s,  -s,-s,-s, -s,-s,s, s,-s,s};
    glGenBuffers(1, &G.cubeVbo); glBindBuffer(GL_ARRAY_BUFFER, G.cubeVbo); glBufferData(GL_ARRAY_BUFFER, sizeof c, c, GL_STATIC_DRAW);
    glGenTextures(1, &G.panelTex); glBindTexture(GL_TEXTURE_2D, G.panelTex);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, PANEL_W, PANEL_H, 0, GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
}

static void createEyes() {
    G.eyeW = vrapi_GetSystemPropertyInt(&G.java, VRAPI_SYS_PROP_SUGGESTED_EYE_TEXTURE_WIDTH);
    G.eyeH = vrapi_GetSystemPropertyInt(&G.java, VRAPI_SYS_PROP_SUGGESTED_EYE_TEXTURE_HEIGHT);
    LOGI("eye buffers %dx%d, VrApi %s", G.eyeW, G.eyeH, vrapi_GetVersionString());
    for (int e = 0; e < 2; e++) {
        Eye &E = G.eye[e];
        E.chain = vrapi_CreateTextureSwapChain2(VRAPI_TEXTURE_TYPE_2D, VRAPI_TEXTURE_FORMAT_8888, G.eyeW, G.eyeH, 1, 3);
        E.length = vrapi_GetTextureSwapChainLength(E.chain);
        E.fbo = new GLuint[E.length];
        glGenFramebuffers(E.length, E.fbo);
        for (int i = 0; i < E.length; i++) {
            GLuint tex = vrapi_GetTextureSwapChainHandle(E.chain, i);
            glBindTexture(GL_TEXTURE_2D, tex);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glBindFramebuffer(GL_FRAMEBUFFER, E.fbo[i]);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex, 0);
            GLenum st = glCheckFramebufferStatus(GL_FRAMEBUFFER);
            if (st != GL_FRAMEBUFFER_COMPLETE) LOGE("FBO incomplete 0x%x", st);
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }
}

static void destroyEyes() {
    for (int e = 0; e < 2; e++) {
        Eye &E = G.eye[e];
        if (E.fbo) { glDeleteFramebuffers(E.length, E.fbo); delete[] E.fbo; E.fbo = nullptr; }
        if (E.chain) { vrapi_DestroyTextureSwapChain(E.chain); E.chain = nullptr; }
    }
}

// ---------------------------------------------------------------- Java bridge (render thread is attached to the VM)
static void bindJava(android_app *app) {
    JNIEnv *env = G.java.Env;
    jclass cls = env->GetObjectClass(app->activity->clazz);
    G.mRequest = env->GetMethodID(cls, "request", "(I)V");
    G.mTake = env->GetMethodID(cls, "take", "()Landroid/graphics/Bitmap;");
    G.mTileAt = env->GetMethodID(cls, "tileAt", "(FF)I");
    G.mActivate = env->GetMethodID(cls, "activate", "(I)V");
    if (!G.mRequest || !G.mTake || !G.mTileAt || !G.mActivate) LOGE("HostActivity methods not found");
}

static void uploadPanelIfNew(android_app *app) {
    JNIEnv *env = G.java.Env;
    jobject bm = env->CallObjectMethod(app->activity->clazz, G.mTake);
    if (!bm) return;
    AndroidBitmapInfo info; void *px = nullptr;
    if (AndroidBitmap_getInfo(env, bm, &info) == 0 && info.width == (uint32_t)PANEL_W && info.height == (uint32_t)PANEL_H &&
        AndroidBitmap_lockPixels(env, bm, &px) == 0) {
        glBindTexture(GL_TEXTURE_2D, G.panelTex);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, PANEL_W, PANEL_H, GL_RGBA, GL_UNSIGNED_BYTE, px);
        AndroidBitmap_unlockPixels(env, bm);
    } else LOGE("panel bitmap unusable");
    env->DeleteLocalRef(bm);
}

// ---------------------------------------------------------------- input / ray
struct Ray { V3 o, d; bool fromController; bool valid; };

static Ray currentRay(const ovrTracking2 &head, double time, uint32_t *buttons) {
    *buttons = 0;
    // find a tracked remote
    if (G.remoteId == 0xFFFFFFFF) {
        for (uint32_t i = 0;; i++) {
            ovrInputCapabilityHeader caps;
            if (vrapi_EnumerateInputDevices(G.ovr, i, &caps) < 0) break;
            if (caps.Type == ovrControllerType_TrackedRemote) { G.remoteId = caps.DeviceID; LOGI("controller found (device %u)", caps.DeviceID); break; }
        }
    }
    V3 headPos = {head.HeadPose.Pose.Position.x, head.HeadPose.Pose.Position.y, head.HeadPose.Pose.Position.z};
    if (G.remoteId != 0xFFFFFFFF) {
        ovrInputStateTrackedRemote st; st.Header.ControllerType = ovrControllerType_TrackedRemote;
        if (vrapi_GetCurrentInputState(G.ovr, G.remoteId, &st.Header) >= 0) *buttons = st.Buttons;
        else { G.remoteId = 0xFFFFFFFF; }
        ovrTracking rt;
        if (G.remoteId != 0xFFFFFFFF && vrapi_GetInputTrackingState(G.ovr, G.remoteId, time, &rt) >= 0) {
            const ovrQuatf &q = rt.HeadPose.Pose.Orientation;
            V3 fwd = rotate(q, V3{0, 0, -1});
            // 3DoF remote has no position: put the hand a little right of and below the head, as the stock arm model does
            V3 right = rotate(head.HeadPose.Pose.Orientation, V3{1, 0, 0});
            V3 origin = headPos + right * 0.18f + V3{0, -0.35f, -0.05f};
            return {origin, fwd, true, true};
        }
    }
    // fallback: gaze
    V3 fwd = rotate(head.HeadPose.Pose.Orientation, V3{0, 0, -1});
    return {headPos, fwd, false, true};
}

static bool hitPanel(const Ray &r, float *u, float *v, V3 *hit) {
    if (fabsf(r.d.z) < 1e-4f) return false;
    float t = (PANEL_Z - r.o.z) / r.d.z;
    if (t <= 0) return false;
    V3 p = r.o + r.d * t;
    *u = p.x / PANEL_WIDTH + 0.5f; *v = 0.5f - p.y / PANEL_HEIGHT; *hit = p;
    return *u >= 0 && *u <= 1 && *v >= 0 && *v <= 1;
}

// ---------------------------------------------------------------- drawing
static ovrMatrix4f mul(const ovrMatrix4f &a, const ovrMatrix4f &b) { return ovrMatrix4f_Multiply(&a, &b); }

static void drawQuad(GLuint prog, const ovrMatrix4f &vp, V3 center, float w, float h) {
    ovrMatrix4f model = ovrMatrix4f_CreateTranslation(center.x, center.y, center.z);
    ovrMatrix4f scale = ovrMatrix4f_CreateScale(w, h, 1.0f);
    ovrMatrix4f m = mul(vp, mul(model, scale));
    glUseProgram(prog);
    glUniformMatrix4fv(glGetUniformLocation(prog, "Mvp"), 1, GL_TRUE, &m.M[0][0]);
    glBindBuffer(GL_ARRAY_BUFFER, G.quadVbo);
    GLint pos = glGetAttribLocation(prog, "pos"), uv = glGetAttribLocation(prog, "uv");
    glEnableVertexAttribArray(pos); glVertexAttribPointer(pos, 3, GL_FLOAT, GL_FALSE, 20, (void *)0);
    glEnableVertexAttribArray(uv); glVertexAttribPointer(uv, 2, GL_FLOAT, GL_FALSE, 20, (void *)12);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
}

static void renderEye(int e, const ovrTracking2 &t, int fboIndex, bool showDot, V3 dotPos) {
    glBindFramebuffer(GL_FRAMEBUFFER, G.eye[e].fbo[fboIndex]);
    glViewport(0, 0, G.eyeW, G.eyeH);
    glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE);
    glClearColor(0, 0, 0, 1); glClear(GL_COLOR_BUFFER_BIT);
    glEnable(GL_SCISSOR_TEST); glScissor(1, 1, G.eyeW - 2, G.eyeH - 2);     // 1px black border avoids edge smear on the warp

    // sky: rotation-only view matrix
    ovrMatrix4f view = t.Eye[e].ViewMatrix;
    ovrMatrix4f rotOnly = view; rotOnly.M[0][3] = rotOnly.M[1][3] = rotOnly.M[2][3] = 0;
    ovrMatrix4f skyMvp = mul(t.Eye[e].ProjectionMatrix, rotOnly);
    glUseProgram(G.skyProg);
    glUniformMatrix4fv(glGetUniformLocation(G.skyProg, "Mvp"), 1, GL_TRUE, &skyMvp.M[0][0]);
    glBindBuffer(GL_ARRAY_BUFFER, G.cubeVbo);
    GLint sp = glGetAttribLocation(G.skyProg, "pos");
    glEnableVertexAttribArray(sp); glVertexAttribPointer(sp, 3, GL_FLOAT, GL_FALSE, 12, nullptr);
    glDrawArrays(GL_TRIANGLES, 0, 36);

    ovrMatrix4f vp = mul(t.Eye[e].ProjectionMatrix, view);
    glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, G.panelTex);
    glUseProgram(G.panelProg); glUniform1i(glGetUniformLocation(G.panelProg, "tex"), 0);
    drawQuad(G.panelProg, vp, V3{0, 0, PANEL_Z}, PANEL_WIDTH, PANEL_HEIGHT);
    if (showDot) {
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        drawQuad(G.dotProg, vp, V3{dotPos.x, dotPos.y, PANEL_Z + 0.01f}, 0.05f, 0.05f);
        glDisable(GL_BLEND);
    }
    glDisable(GL_SCISSOR_TEST);
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
}

// ---------------------------------------------------------------- VR mode / lifecycle
static void enterVr(android_app *app) {
    if (G.ovr || !G.resumed || !G.window) return;
    ovrModeParms mp = vrapi_DefaultModeParms(&G.java);
    mp.Flags |= VRAPI_MODE_FLAG_NATIVE_WINDOW;
    mp.Flags &= ~VRAPI_MODE_FLAG_RESET_WINDOW_FULLSCREEN;
    mp.Display = (size_t)G.display;
    mp.WindowSurface = (size_t)G.window;
    mp.ShareContext = (size_t)G.context;
    G.ovr = vrapi_EnterVrMode(&mp);
    if (!G.ovr) { LOGE("vrapi_EnterVrMode returned null"); return; }
    LOGI("entered VR mode");
    vrapi_SetClockLevels(G.ovr, 2, 2);
    vrapi_SetPerfThread(G.ovr, VRAPI_PERF_THREAD_TYPE_MAIN, (uint32_t)gettid());
    vrapi_SetPerfThread(G.ovr, VRAPI_PERF_THREAD_TYPE_RENDERER, (uint32_t)gettid());
}

static void leaveVr() {
    if (!G.ovr) return;
    vrapi_LeaveVrMode(G.ovr); G.ovr = nullptr; G.remoteId = 0xFFFFFFFF;
    LOGI("left VR mode");
}

static void onCmd(android_app *app, int32_t cmd) {
    switch (cmd) {
        case APP_CMD_RESUME: G.resumed = true; break;
        case APP_CMD_PAUSE: G.resumed = false; break;
        case APP_CMD_INIT_WINDOW: G.window = app->window; break;
        case APP_CMD_TERM_WINDOW: G.window = nullptr; break;
        default: break;
    }
}

void android_main(android_app *app) {
    JNIEnv *env = nullptr;
    app->activity->vm->AttachCurrentThread(&env, nullptr);
    G.java.Vm = app->activity->vm; G.java.Env = env; G.java.ActivityObject = app->activity->clazz;
    app->onAppCmd = onCmd;

    ovrInitParms ip = vrapi_DefaultInitParms(&G.java);
    // Crash found on the Go (abort in vrapi_Initialize): the headers are VrApi 1.9 but this device's loader is 1.1.34.0 and
    // refuses an older requested version. Ask for the loader's own version; the structs we use (projection layer 2, swap chain 2,
    // submit frame 2, tracking 2, input state) keep their layout between those versions.
    ip.MinorVersion = 34; ip.PatchVersion = 0;
    ovrInitializeStatus st = vrapi_Initialize(&ip);
    LOGI("vrapi_Initialize -> %d", (int)st);
    if (st != VRAPI_INITIALIZE_SUCCESS) { LOGE("VrApi init failed; this app needs the headset in VR mode"); app->activity->vm->DetachCurrentThread(); return; }
    if (!initEgl()) { vrapi_Shutdown(); app->activity->vm->DetachCurrentThread(); return; }
    initGl();
    bindJava(app);
    createEyes();
    LOGI("ready");

    while (!app->destroyRequested) {
        int events; android_poll_source *src;
        while (ALooper_pollAll(G.ovr ? 0 : -1, nullptr, &events, (void **)&src) >= 0) {
            if (src) src->process(app, src);
            if (app->destroyRequested) break;
            if (!G.ovr) enterVr(app);
        }
        if (G.ovr && (!G.resumed || !G.window)) leaveVr();
        if (!G.ovr) { enterVr(app); if (!G.ovr) continue; }

        G.frame++;
        double time = vrapi_GetPredictedDisplayTime(G.ovr, G.frame);
        ovrTracking2 tracking = vrapi_GetPredictedTracking2(G.ovr, time);

        uint32_t buttons = 0; float u = 0, v = 0; V3 hit = {0, 0, 0};
        Ray ray = currentRay(tracking, time, &buttons);
        bool onPanel = hitPanel(ray, &u, &v, &hit);
        int tile = onPanel ? (int)env->CallIntMethod(app->activity->clazz, G.mTileAt, u, v) : -1;
        if (tile != G.lastHoverSent) { G.lastHoverSent = tile; env->CallVoidMethod(app->activity->clazz, G.mRequest, tile); }
        uint32_t pressed = buttons & ~G.prevButtons; G.prevButtons = buttons;
        // trigger = ovrButton_A, touchpad click = ovrButton_Enter. On the headset itself, the same bits come from its own trackpad.
        if (onPanel && tile >= 0 && (pressed & (ovrButton_A | ovrButton_Enter))) { LOGI("select tile %d", tile); env->CallVoidMethod(app->activity->clazz, G.mActivate, tile); }
        if (pressed & ovrButton_Back) { LOGI("back: leaving"); ANativeActivity_finish(app->activity); }
        if (G.frame % 600 == 1) LOGI("frame %lld hover=%d controller=%d", G.frame, tile, (int)ray.fromController);

        uploadPanelIfNew(app);

        int idx = (int)(G.frame % G.eye[0].length);
        for (int e = 0; e < 2; e++) renderEye(e, tracking, idx, onPanel, hit);
        glFlush();

        ovrLayerProjection2 layer = vrapi_DefaultLayerProjection2();
        layer.HeadPose = tracking.HeadPose;
        layer.Header.Flags |= VRAPI_FRAME_LAYER_FLAG_CHROMATIC_ABERRATION_CORRECTION;
        for (int e = 0; e < 2; e++) {
            layer.Textures[e].ColorSwapChain = G.eye[e].chain;
            layer.Textures[e].SwapChainIndex = idx;
            layer.Textures[e].TexCoordsFromTanAngles = ovrMatrix4f_TanAngleMatrixFromProjection(&tracking.Eye[e].ProjectionMatrix);
            layer.Textures[e].TextureRect = {0, 0, 1, 1};
        }
        const ovrLayerHeader2 *layers[] = {&layer.Header};
        ovrSubmitFrameDescription2 fd = {};
        fd.Flags = 0; fd.SwapInterval = 1; fd.FrameIndex = G.frame; fd.DisplayTime = time;
        fd.LayerCount = 1; fd.Layers = layers;
        vrapi_SubmitFrame2(G.ovr, &fd);
    }
    leaveVr();
    destroyEyes();
    vrapi_Shutdown();
    app->activity->vm->DetachCurrentThread();
    LOGI("exit");
}
