#version 150

// Sampler0：清晰拷贝（半分辨率降采样）；Sampler1：模糊拷贝（四分之一分辨率）。
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform float InvFbX;
uniform float InvFbY;
uniform float PanelMinX;
uniform float PanelMinY;
uniform float PanelSizeX;
uniform float PanelSizeY;
uniform float RegionMinX;
uniform float RegionMinY;
uniform float RegionSizeX;
uniform float RegionSizeY;
uniform float TexScaleX;
uniform float TexScaleY;
uniform float Radius;
uniform float PxScale;
uniform float TexOn;
uniform float Refract;
uniform float Bevel;
uniform float Ior;
uniform float Dispersion;
uniform float Magnify;
uniform float Specular;
uniform float Shininess;
uniform float Fresnel;
uniform float InnerShadow;
uniform float LightX;
uniform float LightY;
uniform float LightZ;
uniform float Frost;
uniform float Alpha;
uniform float Time;
uniform float Shimmer;
uniform float Rim;
uniform float TintR;
uniform float TintG;
uniform float TintB;
uniform float TintAmt;

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

// 连续曲率圆角：把圆角矩形的欧氏范数换成 2.6 次范数，四角更接近苹果那种连续曲率。
float sdGlassBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    vec2 m = max(q, 0.0);
    float outside = pow(pow(m.x + 0.0001, 2.6) + pow(m.y + 0.0001, 2.6), 1.0 / 2.6);
    return outside + min(max(q.x, q.y), 0.0) - r;
}

// 斯涅尔折射：入射光垂直射向屏幕，返回折射光线在屏幕平面上的偏移（以玻璃厚度为 1）。
vec2 refractedOffset(vec3 I, vec3 N, float ior) {
    vec3 R = refract(I, N, 1.0 / ior);
    if (dot(R, R) < 0.000001) {
        return vec2(0.0);
    }
    return R.xy / max(-R.z, 0.25);
}

void main() {
    vec2 fb = vec2(1.0 / InvFbX, 1.0 / InvFbY);
    vec2 suv = gl_FragCoord.xy * vec2(InvFbX, InvFbY);
    vec2 size = vec2(PanelSizeX, PanelSizeY) * fb;
    vec2 b = size * 0.5;
    vec2 p = (suv - vec2(PanelMinX, PanelMinY)) * fb - b;
    float r = min(Radius, min(b.x, b.y));
    float d = sdGlassBox(p, b, r);
    float mask = 1.0 - smoothstep(-0.75, 0.75, d);
    if (mask <= 0.002) {
        discard;
    }

    // 外法线：屏幕空间 SDF 梯度
    vec2 g = vec2(
        sdGlassBox(p + vec2(1.0, 0.0), b, r) - sdGlassBox(p - vec2(1.0, 0.0), b, r),
        sdGlassBox(p + vec2(0.0, 1.0), b, r) - sdGlassBox(p - vec2(0.0, 1.0), b, r));
    float glen = length(g);
    vec2 n2 = glen > 0.0001 ? g / glen : vec2(0.0, 1.0);

    // 凸透镜剖面：边缘陡、中心平
    float s = -d;
    float bevel = clamp(Bevel * PxScale, 1.0, max(min(b.x, b.y), 1.0));
    float t = clamp(s / bevel, 0.0, 1.0);
    float u = 1.0 - t;
    float slope = min(u / sqrt(max(1.0 - u * u, 0.04)), 4.0);
    vec3 N = normalize(vec3(n2 * slope, 1.0));
    vec3 V = vec3(0.0, 0.0, 1.0);
    vec3 I = vec3(0.0, 0.0, -1.0);

    float edge = 1.0 - smoothstep(0.0, 4.0 * PxScale, s);
    vec3 tint = vec3(TintR, TintG, TintB);
    vec3 col;
    if (TexOn > 0.5) {
        vec2 centre = vec2(PanelMinX, PanelMinY) + vec2(PanelSizeX, PanelSizeY) * 0.5;
        // 中心轻微放大：取样位置向中心收拢
        vec2 pos = centre + (suv - centre) * (1.0 - Magnify * t);
        vec2 toTex = vec2(TexScaleX, TexScaleY) / max(vec2(RegionSizeX, RegionSizeY), vec2(0.00001));
        vec2 base = (pos - vec2(RegionMinX, RegionMinY)) * toTex;
        vec2 unit = vec2(InvFbX, InvFbY) * toTex;
        float thick = bevel * Refract;
        // 色散只出现在最陡的边缘，中心保持干净
        float disp = Dispersion * pow(1.0 - t, 3.0);
        vec2 oR = refractedOffset(I, N, max(Ior - disp, 1.01)) * thick;
        vec2 oG = refractedOffset(I, N, max(Ior, 1.01)) * thick;
        vec2 oB = refractedOffset(I, N, Ior + disp) * thick;
        vec3 sharp = vec3(
            texture(Sampler0, clamp(base + oR * unit, 0.0, 1.0)).r,
            texture(Sampler0, clamp(base + oG * unit, 0.0, 1.0)).g,
            texture(Sampler0, clamp(base + oB * unit, 0.0, 1.0)).b);
        // 边缘通透、中心磨砂：模糊拷贝按绿通道的折射位置取一次，与清晰拷贝混合。
        vec3 soft = texture(Sampler1, clamp(base + oG * unit, 0.0, 1.0)).rgb;
        col = mix(sharp, soft, Frost * smoothstep(0.0, 1.0, t));
        float l = dot(col, LUMA);
        col = mix(vec3(l), col, 1.10);
        col = mix(col, tint, TintAmt * mix(1.0, 0.72, smoothstep(0.30, 0.85, l)));
    } else {
        col = tint;
    }
    col += vec3(0.012);

    // 光照：左上受光。lit 是该处边缘朝向受光侧的程度，back 是背光侧。
    vec2 ld = normalize(vec2(LightX, LightY));
    float lit = clamp(dot(n2, ld), 0.0, 1.0);
    float lit2 = lit * lit;
    float back = clamp(dot(n2, -ld), 0.0, 1.0);
    float lift = 0.5 + 0.5 * clamp(LightZ, 0.0, 1.0);

    // 受光侧宽光带：沿斜面从边缘向内衰减，强度随朝向平方变化（不是一圈均匀白边）
    float band = 1.0 - smoothstep(0.0, bevel * 0.9, s);
    col += vec3(band * lit2 * Specular * 0.55 * lift);
    // 镜面细线：只在受光最强的转角出现，Shininess 越大越窄
    float line = 1.0 - smoothstep(0.0, 1.4 * PxScale, abs(d + 1.0 * PxScale));
    col += vec3(line * pow(lit, max(Shininess, 1.0) * 0.12) * Specular * 0.85 * lift);
    // 背光侧边缘光：弱、偏冷
    col += vec3(0.72, 0.84, 1.0) * (band * back * back * Rim * 0.22);
    // 菲涅尔：整圈微弱
    float fres = pow(1.0 - max(dot(N, V), 0.0), 5.0) * Fresnel;
    col += vec3(fres) * (0.25 + 0.75 * lit);

    // 背光侧内阴影
    float shade = (1.0 - smoothstep(0.0, bevel * 1.6, s)) * back;
    col -= vec3(shade * InnerShadow);

    if (Shimmer > 0.5) {
        float along = p.x / max(b.x, 1.0) * 0.5 + 0.5;
        float down = 0.5 - p.y / max(b.y, 1.0) * 0.5;
        float diag = along * 0.82 + down * 0.18;
        float band2 = 1.0 - smoothstep(0.0, 0.16, abs(diag - (fract(Time * 0.085) * 2.4 - 0.7)));
        col += vec3(band2 * 0.075) * (0.3 + 0.7 * edge);
    }

    fragColor = vec4(clamp(col, 0.0, 1.0), mask * Alpha);
}