#extension GL_OES_EGL_image_external : require
precision mediump float;

uniform samplerExternalOES uCamTexture;
varying vec2 vTexCoord;

uniform int uMode;          // 0: iPhone Clear, 1: Mixing Light, 2: Sunlight, 3: Soft Bloom, 4: Monkey Max, 5: Max Filter
uniform float uIntensity;
uniform float uRayStrength;
uniform vec2 uSunPos;
uniform float uTime;

// Mild iPhone-style clarity: natural contrast + clean highlights, no heavy cast.
vec3 iphoneClear(vec3 col) {
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    float c = smoothstep(0.05, 0.95, luma);
    vec3 lifted = col * (0.94 + 0.14 * c) + vec3(0.018);
    float mid = smoothstep(0.22, 0.78, luma);
    lifted = mix(lifted, lifted * 1.04 + vec3(0.01), mid * 0.35);
    float hi = smoothstep(0.72, 0.98, luma);
    lifted = mix(lifted, min(lifted, vec3(0.98)), hi * 0.25);
    return clamp(lifted, 0.0, 1.0);
}

// Edge-preserving skin smooth: blur midtones, keep edges sharp.
vec3 skinSmooth(vec3 col, vec2 uv) {
    vec2 texel = vec2(1.0 / 720.0, 1.0 / 1280.0);
    vec3 sum = col * 4.0;
    float wsum = 4.0;
    for (int i = -2; i <= 2; i++) {
        for (int j = -2; j <= 2; j++) {
            if (i == 0 && j == 0) continue;
            vec2 o = vec2(float(i), float(j)) * texel;
            vec3 s = texture2D(uCamTexture, uv + o).rgb;
            float d = length(s - col);
            float w = exp(-d * d * 40.0) * exp(-float(i*i + j*j) * 0.5);
            sum += s * w;
            wsum += w;
        }
    }
    vec3 blurred = sum / wsum;
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    float skin = smoothstep(0.15, 0.65, luma) * (1.0 - smoothstep(0.75, 0.95, luma));
    return mix(col, blurred, skin * 0.55);
}

// Teal-orange cinematic grade, LUT-style.
vec3 tealOrange(vec3 col) {
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 shadows = vec3(0.05, 0.12, 0.18);   // teal shadows
    vec3 midtones = vec3(1.0, 0.98, 0.95);
    vec3 highlights = vec3(1.0, 0.72, 0.45); // warm orange highlights
    vec3 graded = col;
    graded = mix(graded, graded + shadows * (1.0 - luma), 0.35);
    graded = mix(graded, graded * midtones, 0.15);
    graded = mix(graded, graded * highlights, smoothstep(0.4, 0.9, luma) * 0.4);
    // slight saturation push
    float g = dot(graded, vec3(0.299, 0.587, 0.114));
    graded = mix(vec3(g), graded, 1.15);
    return clamp(graded, 0.0, 1.0);
}

// Sharp contrast + clarity.
vec3 sharpContrast(vec3 col) {
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    float c = smoothstep(0.02, 0.98, luma);
    vec3 lifted = col * (0.9 + 0.22 * c) + vec3(0.01);
    float hi = smoothstep(0.7, 0.98, luma);
    lifted = mix(lifted, min(lifted, vec3(0.97)), hi * 0.3);
    return clamp(lifted, 0.0, 1.0);
}

// Procedural Monkey Max mask centered on frame (works without face ML).
vec3 monkeyMax(vec3 col, vec2 uv) {
    vec2 faceC = vec2(0.50, 0.48);
    vec2 faceR = vec2(0.30, 0.40);
    vec2 p = (uv - faceC) / faceR;
    float faceMask = 1.0 - smoothstep(0.82, 1.05, length(p * vec2(1.0, 1.12)));
    float earL = 1.0 - smoothstep(0.10, 0.20, length((uv - vec2(0.26, 0.30)) / vec2(0.14, 0.13)));
    float earR = 1.0 - smoothstep(0.10, 0.20, length((uv - vec2(0.74, 0.30)) / vec2(0.14, 0.13)));
    float ears = max(earL, earR);
    vec2 muzzleP = (uv - vec2(0.50, 0.58)) / vec2(0.16, 0.12);
    float muzzle = 1.0 - smoothstep(0.75, 1.05, length(muzzleP));
    float eyeL = 1.0 - smoothstep(0.04, 0.09, length((uv - vec2(0.40, 0.44)) / vec2(0.07, 0.05)));
    float eyeR = 1.0 - smoothstep(0.04, 0.09, length((uv - vec2(0.60, 0.44)) / vec2(0.07, 0.05)));
    float eyes = max(eyeL, eyeR);
    vec3 fur = vec3(0.45, 0.28, 0.14);
    vec3 muzzleCol = vec3(0.92, 0.78, 0.58);
    vec3 eyeDark = vec3(0.08, 0.05, 0.03);
    vec3 outc = col;
    outc = mix(outc, mix(outc, fur, 0.72), max(faceMask, ears) * 0.92);
    outc = mix(outc, muzzleCol, muzzle * faceMask * 0.85);
    outc = mix(outc, eyeDark, eyes * 0.95);
    float edge = smoothstep(0.0, 0.35, faceMask + ears * 0.6);
    return mix(col, outc, edge);
}

void main() {
    vec4 base = texture2D(uCamTexture, vTexCoord);
    vec3 col = iphoneClear(base.rgb);

    if (uMode == 0 || uIntensity <= 0.001) {
        gl_FragColor = vec4(mix(base.rgb, col, max(uIntensity, 0.55)), base.a);
        return;
    }

    vec2 delta = vTexCoord - uSunPos;
    float dist = length(delta);
    vec3 warm = vec3(1.0, 0.78, 0.52);

    if (uMode == 1) {
        float luminance = dot(col, vec3(0.299, 0.587, 0.114));
        vec3 warmFill = col * vec3(1.10, 1.045, 0.94) + vec3(0.025, 0.012, 0.0);
        vec3 coolFill = col * vec3(0.96, 1.025, 1.10) + vec3(0.0, 0.008, 0.02);
        col = mix(coolFill, warmFill, smoothstep(0.18, 0.82, luminance));
        col += vec3(0.018) * (1.0 - abs(luminance - 0.5));
    } else if (uMode == 2) {
        float glow = 1.0 - smoothstep(0.02, 0.78, dist);
        float angle = atan(delta.y, delta.x);
        float rayPattern = 0.5 + 0.5 * cos(angle * 12.0 + uTime * 0.18);
        float rays = pow(rayPattern, 5.0) * (1.0 - smoothstep(0.10, 0.95, dist));
        col += warm * (glow * 0.30 + rays * uRayStrength * 0.22);
        col.r *= 1.0 + glow * 0.08;
        col.g *= 1.0 + glow * 0.035;
    } else if (uMode == 3) {
        float luminance = dot(col, vec3(0.299, 0.587, 0.114));
        float highlights = smoothstep(0.48, 0.96, luminance);
        float softLift = smoothstep(0.05, 0.95, luminance);
        col = mix(col, col * vec3(1.045, 1.025, 1.015) + vec3(0.035, 0.026, 0.02),
                  0.45 + 0.25 * softLift);
        col += vec3(1.0, 0.88, 0.72) * highlights * 0.10;
    } else if (uMode == 4) {
        col = monkeyMax(col, vTexCoord);
    } else if (uMode == 5) {
        // Max Filter: skin smooth -> teal-orange grade -> sharp contrast
        col = skinSmooth(col, vTexCoord);
        col = tealOrange(col);
        col = sharpContrast(col);
    }

    gl_FragColor = vec4(mix(base.rgb, clamp(col, 0.0, 1.0), uIntensity), base.a);
}
