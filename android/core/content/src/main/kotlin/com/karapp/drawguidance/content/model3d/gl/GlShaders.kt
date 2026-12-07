package com.karapp.drawguidance.content.model3d.gl

/**
 * v24 ekran kartı çizicisinin GLSL ES 1.00 gölgelendiricileri. Yüzey ışığı yazılım çizicisiyle ([com.karapp.drawguidance
 * .content.model3d.Renderer]) aynı modeldir: Lambert + Blinn-Phong parlama, metalde gökyüzü/zemin yansıması, camda
 * kenara doğru artan örtücülük (Fresnel), ışıklı malzeme ve seçili yüzde vurgu rengi karışımı.
 */
internal object GlShaders {

    private const val PRECISION = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
"""

    const val SURFACE_VS = """
attribute vec3 aPos;
attribute vec3 aNormal;
attribute vec2 aUv;
uniform mat4 uViewProj;
uniform mat4 uModel;
uniform mat3 uNormal;
uniform float uUvScale;
uniform vec3 uGradAxis;
uniform vec2 uGradRange;
varying vec3 vN;
varying vec2 vUv;
varying float vG;
void main() {
    vN = uNormal * aNormal;
    vUv = aUv * uUvScale;
    vG = (dot(aPos, uGradAxis) - uGradRange.x) * uGradRange.y;
    gl_Position = uViewProj * (uModel * vec4(aPos, 1.0));
}
"""

    val SURFACE_FS = PRECISION + """
varying vec3 vN;
varying vec2 vUv;
uniform vec3 uL;
uniform vec3 uH;
uniform vec3 uT;
uniform vec3 uLightColor;
uniform float uAmbient;
uniform float uIntensity;
uniform vec4 uColor;
uniform float uKind;
uniform float uSpec;
uniform float uExp;
uniform float uTextured;
uniform sampler2D uTex;
uniform float uSelected;
uniform vec3 uHighlight;
uniform vec4 uGradColor;
uniform float uStyle;
uniform vec3 uE0;
uniform vec3 uE1;
uniform vec3 uE2;
uniform vec3 uEC0;
uniform vec3 uEC1;
uniform vec3 uEC2;
uniform vec3 uEH0;
uniform vec3 uEH1;
uniform vec3 uEH2;
uniform float uStudio;
uniform float uExposure;
uniform float uPremul;
varying float vG;
vec3 capv(vec3 x) {
    vec3 k = vec3(0.8);
    vec3 soft = k + 0.2 * (1.0 - exp(-max(x - k, 0.0) / 0.2));
    return mix(x, soft, step(k, x));
}
vec3 extraSpec(vec3 n, vec3 e, vec3 h, vec3 c, vec3 base, float metal) {
    if (dot(n, e) <= 0.0) return vec3(0.0);
    float sp = uSpec * pow(max(0.0, dot(n, h)), uExp);
    return mix(sp * c, (c.r + c.g + c.b) / 3.0 * sp * (0.3 + 0.7 * base), metal);
}
void main() {
    if (uStyle > 1.5) {
        gl_FragColor = uSelected > 0.5 ? vec4(0.86, 0.92, 1.0, 1.0) : vec4(1.0, 1.0, 1.0, 1.0);
        return;
    }
    vec3 n = normalize(vN);
    float ndv = dot(n, uT);
    if (ndv < 0.0) n = -n;
    vec3 base = uColor.rgb;
    if (uGradColor.a > 0.5) base = mix(uColor.rgb, uGradColor.rgb, clamp(vG, 0.0, 1.0));
    else if (uTextured > 0.5) base *= texture2D(uTex, vUv).rgb;
    if (uKind > 3.5) {
        gl_FragColor = vec4(min(base * 1.08, vec3(1.0)), uColor.a);
        return;
    }
    float ndl = dot(n, uL);
    float amb = uAmbient * (0.82 + 0.18 * n.y);
    float diff = max(0.0, ndl) * uIntensity * (1.0 - uAmbient * 0.5);
    float metal = (uKind > 1.5 && uKind < 2.5) ? 1.0 : 0.0;
    float lit = amb + diff * mix(1.0, 0.75, metal);
    float ek = mix(1.0, 0.75, metal) * (1.0 - uAmbient * 0.5);
    vec3 ed = (max(0.0, dot(n, uE0)) * uEC0 + max(0.0, dot(n, uE1)) * uEC1 + max(0.0, dot(n, uE2)) * uEC2) * ek;
    if (uStyle > 0.5) { lit += (ed.r + ed.g + ed.b) / 3.0; lit = lit < 0.42 ? 0.5 : (lit < 0.78 ? 0.78 : 1.0); }
    vec3 col = base * lit * (0.6 + 0.4 * uLightColor);
    if (uStyle < 0.5) {
        col += base * ed;
        if (uSpec > 0.0) col += extraSpec(n, uE0, uEH0, uEC0, base, metal) + extraSpec(n, uE1, uEH1, uEC1, base, metal) + extraSpec(n, uE2, uEH2, uEC2, base, metal);
    }
    if (uSpec > 0.0 && ndl > 0.0) {
        float ndh = max(0.0, dot(n, uH));
        float s = uSpec * pow(ndh, uExp) * uIntensity;
        if (uStyle > 0.5) s = s > 0.35 ? 0.35 : 0.0;
        col += mix(s * uLightColor, s * (0.3 + 0.7 * base), metal);
    }
    if (metal > 0.5) {
        float rv = 2.0 * abs(ndv) * n.y - uT.y;
        float e = clamp(rv * 0.5 + 0.5, 0.0, 1.0);
        col += (0.18 + 0.55 * e * e) * base * 0.6;
    }
    float alpha = uColor.a;
    if (uKind > 2.5 && uKind < 3.5) {
        float fr = 1.0 - abs(ndv);
        fr = fr * fr;
        alpha = clamp(uColor.a * (0.3 + 0.6 * fr) + 0.08, 0.05, 1.0);
        col += vec3(0.25, 0.25, 0.3) * fr;
    }
    if (uStudio > 0.5) col = capv(col * uExposure);
    if (uSelected > 0.5) col = col * 0.55 + uHighlight * 0.45;
    col = clamp(col, 0.0, 1.0);
    gl_FragColor = uPremul > 0.5 ? vec4(col * alpha, alpha) : vec4(col, alpha);
}
"""

    /**
     * Ekran uzayında kalınlığı olan çizgi (kenar, ızgara, 3B fırça çizgisi): her parça iki üçgen; köşeler ekranda
     * çizgiye dik yönde açılır. Dış hat adayı kenar (aInfo.z = 1) yalnız iki yüzünden biri bakana dönükken çizilir.
     * Uçlar bakana doğru [uBias] kadar çekilir (yüzeyin içinde kaybolmasın; ekrandaki yeri değişmez).
     */
    const val LINE_VS = """
attribute vec3 aP0;
attribute vec3 aP1;
attribute vec3 aN1;
attribute vec3 aN2;
attribute vec3 aInfo;
uniform mat4 uViewProj;
uniform mat4 uModel;
uniform mat3 uNormal;
uniform vec3 uEye;
uniform vec3 uToViewer;
uniform float uPersp;
uniform vec2 uHalf;
uniform float uWidth;
uniform float uWorldWidth;
uniform float uBias;
uniform float uWire;
uniform float uPointAlpha;
varying float vAlpha;
void main() {
    // v58 B1 3B fırça çizgisinde nokta başına örtücülük (aN1.z / aN2.z); kenar ve ızgarada 1
    vAlpha = (uPointAlpha > 0.5 && aInfo.z < 0.5) ? (aInfo.x < 0.5 ? aN1.z : aN2.z) : 1.0;
    vec3 w0 = (uModel * vec4(aP0, 1.0)).xyz;
    vec3 w1 = (uModel * vec4(aP1, 1.0)).xyz;
    float keep = 1.0;
    vec3 v0 = uToViewer;
    vec3 v1 = uToViewer;
    if (uPersp > 0.5) {
        v0 = normalize(uEye - w0);
        v1 = normalize(uEye - w1);
    }
    if (aInfo.z > 0.5 && uWire < 0.5) {
        vec3 v = uPersp > 0.5 ? (uEye - w0) : uToViewer;
        float a = dot(uNormal * aN1, v);
        float b = dot(uNormal * aN2, v);
        if ((a > 0.0) == (b > 0.0)) keep = 0.0;
    }
    vec4 c0 = uViewProj * vec4(w0 + v0 * uBias, 1.0);
    vec4 c1 = uViewProj * vec4(w1 + v1 * uBias, 1.0);
    if (c0.w <= 1e-5 || c1.w <= 1e-5) keep = 0.0;
    vec2 s0 = c0.xy / c0.w * uHalf;
    vec2 s1 = c1.xy / c1.w * uHalf;
    vec2 d = s1 - s0;
    float len = length(d);
    vec2 dir = len > 1e-4 ? d / len : vec2(1.0, 0.0);
    vec2 nrm = vec2(-dir.y, dir.x);
    vec4 c = aInfo.x < 0.5 ? c0 : c1;
    float hw = 0.5 * uWidth;
    if (uWorldWidth > 0.0) {
        float wm = (aInfo.z < 0.5 && aN1.y > 0.5) ? (aInfo.x < 0.5 ? aN1.x : aN2.x) : 1.0;
        hw = max(0.6, 0.5 * uWorldWidth * wm / (uPersp > 0.5 ? c.w : 1.0));
    }
    float along = aInfo.x < 0.5 ? -1.0 : 1.0;
    vec2 off = (nrm * aInfo.y + dir * along) * hw;
    c.xy += off / uHalf * c.w;
    gl_Position = keep > 0.5 ? c : vec4(0.0, 0.0, 2.0, 1.0);
}
"""

    val LINE_FS = PRECISION + """
uniform vec4 uColor;
uniform float uPremul;
varying float vAlpha;
void main() {
    float a = uColor.a * vAlpha;
    gl_FragColor = uPremul > 0.5 ? vec4(uColor.rgb * a, a) : vec4(uColor.rgb, a);
}
"""

    /**
     * v59 C1 3B fırça çizgisi. Şerit: her örnekte iki köşe (aI.x = −1/+1 kesit), komşu noktalarla sivri birleşim (kırık
     * birleşim sınırlı), uçlarda kare başlık. Kameraya dönük şerit ekranda açılır (kalınlık aynı); düzleme yatık şerit
     * dünyada düzlemin içinde açılır (yandan bakınca incelir). Damga: her damga dörtgen (aI.xy köşe), çizginin yönüne göre
     * döner; kameraya ya da düzleme döner. Renk köşede paketli (r·65536 + g·256 + b). Işık için kesit vektörleri (S, T)
     * ışık ve yarı vektörle çarpılır (yazılım çizicisinde `Material3.terms`).
     */
    const val STROKE_VS = """
attribute vec3 aP;
attribute vec3 aA;
attribute vec3 aB;
attribute vec4 aI;
attribute float aC;
uniform mat4 uViewProj;
uniform vec3 uEye;
uniform vec3 uToViewer;
uniform float uPersp;
uniform vec2 uHalf;
uniform float uWorldWidth;
uniform float uWidthW;
uniform float uBias;
uniform float uFacing;
uniform vec3 uN;
uniform float uStamp;
uniform vec3 uL;
uniform float uGrainMode;
uniform float uGrainScale;
uniform vec3 uAxU;
uniform vec3 uAxV;
varying vec2 vLocal;
varying vec2 vGuv;
varying float vAlpha;
varying vec3 vColor;
varying vec4 vLt;

vec3 unpackRgb(float c) {
    float r = floor(c / 65536.0);
    float g = floor((c - r * 65536.0) / 256.0);
    float b = c - r * 65536.0 - g * 256.0;
    return vec3(r, g, b) / 255.0;
}
vec2 toScreen(vec4 c) { return c.xy / c.w * uHalf; }
vec3 eyeDir(vec3 p) { return uPersp > 0.5 ? normalize(uEye - p) : uToViewer; }

void main() {
    vColor = unpackRgb(aC);
    vAlpha = aI.w;
    vec3 P = aP;
    vec3 E = eyeDir(P);
    vec3 world = P;
    vec4 clip = vec4(0.0, 0.0, 2.0, 1.0);
    vec3 S = vec3(0.0);
    vec3 Tn = E;
    if (uFacing > 0.5) Tn = dot(uN, E) < 0.0 ? -uN : uN;
    float tileW = max(4.0 * uGrainScale * uWidthW, 1e-5);
    if (uStamp < 0.5) {
        float side = aI.x;
        float wm = aI.z;
        vLocal = vec2(0.0, side);
        vec3 d0 = P - aA;
        vec3 d1 = aB - P;
        bool hasPrev = dot(d0, d0) > 1e-14;
        bool hasNext = dot(d1, d1) > 1e-14;
        vec3 n0 = hasPrev ? normalize(d0) : vec3(0.0);
        vec3 n1 = hasNext ? normalize(d1) : vec3(0.0);
        vec3 tw = n0 + n1;
        if (dot(tw, tw) < 1e-8) tw = hasNext ? n1 : (hasPrev ? n0 : vec3(1.0, 0.0, 0.0));
        tw = normalize(tw);
        if (uFacing > 0.5) {
            vec3 seg = hasNext ? n1 : (hasPrev ? n0 : tw);
            vec3 sw = cross(uN, tw);
            sw = dot(sw, sw) > 1e-12 ? normalize(sw) : vec3(0.0, 1.0, 0.0);
            vec3 sp = cross(uN, seg);
            sp = dot(sp, sp) > 1e-12 ? normalize(sp) : sw;
            float miter = 1.0 / max(dot(sw, sp), 0.5);
            float hw = 0.5 * uWidthW * wm;
            world = P + sw * hw * miter * side;
            if (!hasPrev) world -= tw * hw;
            if (!hasNext) world += tw * hw;
            clip = uViewProj * vec4(world + E * uBias, 1.0);
        } else {
            vec4 cp = uViewProj * vec4(aA + eyeDir(aA) * uBias, 1.0);
            vec4 cc = uViewProj * vec4(P + E * uBias, 1.0);
            vec4 cn = uViewProj * vec4(aB + eyeDir(aB) * uBias, 1.0);
            vec2 sc = toScreen(cc);
            vec2 e0 = sc - toScreen(cp);
            vec2 e1 = toScreen(cn) - sc;
            float l0 = hasPrev ? length(e0) : 0.0;
            float l1 = hasNext ? length(e1) : 0.0;
            vec2 t0 = l0 > 1e-4 ? e0 / l0 : vec2(0.0);
            vec2 t1 = l1 > 1e-4 ? e1 / l1 : vec2(0.0);
            vec2 t = t0 + t1;
            if (length(t) < 1e-4) t = l1 > 1e-4 ? t1 : (l0 > 1e-4 ? t0 : vec2(1.0, 0.0));
            t = normalize(t);
            vec2 nrm = vec2(-t.y, t.x);
            vec2 seg = l1 > 1e-4 ? t1 : (l0 > 1e-4 ? t0 : t);
            float miter = 1.0 / max(dot(nrm, vec2(-seg.y, seg.x)), 0.5);
            float hw = max(0.6, 0.5 * uWorldWidth * wm / (uPersp > 0.5 ? cc.w : 1.0));
            vec2 off = nrm * hw * miter * side;
            if (!hasPrev) off -= t * hw;
            if (!hasNext) off += t * hw;
            clip = cc;
            if (cc.w <= 1e-5 || cp.w <= 1e-5 || cn.w <= 1e-5) clip = vec4(0.0, 0.0, 2.0, 1.0);
            else clip.xy += off / uHalf * clip.w;
            vec3 sx = cross(E, tw);
            S = dot(sx, sx) > 1e-12 ? normalize(sx) : vec3(0.0);
        }
        vGuv = vec2(aI.y / tileW, (side * 0.5 + 0.5) / (4.0 * uGrainScale));
    } else {
        vec2 corner = aI.xy;
        vLocal = corner;
        float size = aB.x;
        float rot = aB.y;
        float c = cos(rot);
        float s = sin(rot);
        if (uFacing > 0.5) {
            vec3 e1 = aA - uN * dot(uN, aA);
            e1 = dot(e1, e1) > 1e-12 ? normalize(e1) : normalize(cross(uN, abs(uN.y) > 0.9 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
            vec3 e2 = cross(uN, e1);
            vec3 a1 = e1 * c + e2 * s;
            vec3 a2 = e2 * c - e1 * s;
            world = P + (a1 * corner.x + a2 * corner.y) * 0.5 * size;
            clip = uViewProj * vec4(world + E * uBias, 1.0);
        } else {
            vec4 cc = uViewProj * vec4(P + E * uBias, 1.0);
            vec4 cd = uViewProj * vec4(P + aA * size + E * uBias, 1.0);
            vec2 u = toScreen(cd) - toScreen(cc);
            float lu = length(u);
            u = lu > 1e-4 ? u / lu : vec2(1.0, 0.0);
            vec2 a1 = vec2(u.x * c - u.y * s, u.x * s + u.y * c);
            vec2 a2 = vec2(-a1.y, a1.x);
            float hw = max(0.6, 0.5 * uWorldWidth * (size / max(uWidthW, 1e-6)) / (uPersp > 0.5 ? cc.w : 1.0));
            clip = cc;
            if (cc.w <= 1e-5) clip = vec4(0.0, 0.0, 2.0, 1.0);
            else clip.xy += (a1 * corner.x + a2 * corner.y) * hw / uHalf * clip.w;
            vec3 sx = cross(E, aA);
            S = dot(sx, sx) > 1e-12 ? normalize(sx) : vec3(0.0);
        }
        vGuv = vec2((aI.z + corner.x * 0.5 * size) / tileW, (corner.y * 0.5 + 0.5) / (4.0 * uGrainScale));
    }
    if (uGrainMode > 0.5 && uGrainMode < 1.5) vGuv = vec2(dot(world, uAxU), dot(world, uAxV)) / (0.6 * uGrainScale);
    vec3 H = normalize(uL + E);
    vLt = vec4(dot(S, uL), dot(Tn, uL), dot(S, H), dot(Tn, H));
    gl_Position = clip;
}
"""

    val STROKE_FS = PRECISION + """
uniform float uHard;
uniform float uWet;
uniform float uBurn;
uniform float uGrainOn;
uniform float uGrainDepth;
uniform float uGrainMode;
uniform float uGrainScale;
uniform float uShape;
uniform float uMaterial;
uniform float uSpecK;
uniform float uSpecExp;
uniform float uDiff;
uniform float uAmb;
uniform float uInt;
uniform float uOpacity;
uniform float uPremul;
uniform sampler2D uGrain;
varying vec2 vLocal;
varying vec2 vGuv;
varying float vAlpha;
varying vec3 vColor;
varying vec4 vLt;

float radial(vec2 p) {
    if (uShape < 0.5) return abs(p.y);
    if (uShape < 1.5) return length(p);
    if (uShape < 2.5) return max(length(vec2(p.x, p.y - 0.75)), length(vec2(p.x, p.y + 0.75))) / 1.25;
    float a = atan(p.y, p.x) + 1.5707963;
    float f = fract(a * 5.0 / 6.2831853);
    return length(p) / (0.45 + 0.55 * abs(f - 0.5) * 2.0);
}

void main() {
    float v = radial(vLocal);
    if (v > 1.0) discard;
    float f = uHard >= 0.999 ? 1.0 : 1.0 - smoothstep(min(uHard, 0.995), 1.0, v);
    if (uWet > 0.0) f *= (1.0 - 0.55 * uWet) + 0.55 * uWet * smoothstep(0.35, 0.95, v);
    float a = vAlpha * uOpacity * f;
    if (uGrainOn > 0.5) {
        vec2 guv = uGrainMode > 1.5 ? gl_FragCoord.xy / (128.0 * uGrainScale) : vGuv;
        a *= 1.0 - uGrainDepth * (1.0 - texture2D(uGrain, guv).r);
    }
    if (a <= 0.002) discard;
    vec3 c = vColor;
    if (uBurn > 0.0) c *= 1.0 - 0.45 * uBurn * smoothstep(0.5, 1.0, v);
    if (uMaterial > 0.5) {
        float vs = clamp(vLocal.y, -1.0, 1.0);
        float q = sqrt(max(0.0, 1.0 - vs * vs));
        float ndl = vLt.x * vs + vLt.y * q;
        float ndh = vLt.z * vs + vLt.w * q;
        float diff = (uAmb + (1.0 - uAmb) * max(ndl, 0.0) * uInt) * uDiff;
        float spec = uSpecK > 0.0 ? uSpecK * pow(max(ndh, 0.0), uSpecExp) : 0.0;
        c = clamp(c * diff + spec * (uMaterial > 3.5 ? c : vec3(1.0)), 0.0, 1.0);
    }
    a = min(a, 1.0);
    gl_FragColor = uPremul > 0.5 ? vec4(c * a, a) : vec4(c, a);
}
"""

    /** Gölge: parçanın köşeleri ışık yönünde zemine izdüşürülür; zemin bölgesi dokuya (beyaz = gölge). */
    const val SHADOW_VS = """
attribute vec3 aPos;
uniform mat4 uModel;
uniform vec3 uL;
uniform float uLy;
uniform float uGround;
uniform vec3 uRegion;
void main() {
    vec3 w = (uModel * vec4(aPos, 1.0)).xyz;
    float t = (w.y - uGround) / uLy;
    vec2 p = vec2(w.x - uL.x * t, w.z - uL.z * t);
    gl_Position = vec4((p - uRegion.xy) / uRegion.z, 0.0, 1.0);
}
"""

    val WHITE_FS = PRECISION + """
void main() { gl_FragColor = vec4(1.0); }
"""

    const val BLUR_VS = """
attribute vec2 aPos;
varying vec2 vUv;
void main() {
    vUv = aPos * 0.5 + 0.5;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    val BLUR_FS = PRECISION + """
uniform sampler2D uTex;
uniform vec2 uStep;
varying vec2 vUv;
void main() {
    float s = 0.0;
    for (int i = -4; i <= 4; i++) s += texture2D(uTex, vUv + uStep * float(i)).r;
    gl_FragColor = vec4(s / 9.0, 0.0, 0.0, 1.0);
}
"""

    const val GROUND_VS = """
attribute vec3 aPos;
uniform mat4 uViewProj;
uniform vec3 uRegion;
varying vec2 vUv;
void main() {
    vUv = (aPos.xz - uRegion.xy) / uRegion.z * 0.5 + 0.5;
    gl_Position = uViewProj * vec4(aPos, 1.0);
}
"""

    val GROUND_FS = PRECISION + """
uniform sampler2D uTex;
uniform float uStrength;
varying vec2 vUv;
void main() {
    float m = texture2D(uTex, vUv).r;
    gl_FragColor = vec4(0.0, 0.0, 0.0, clamp(m * uStrength, 0.0, 0.6));
}
"""

    /** v59 C4 dolu zemin (tek renk; renk yazılım çizicideki gibi işlemcide hesaplanır). */
    const val FLOOR_VS = """
attribute vec3 aPos;
uniform mat4 uViewProj;
void main() { gl_Position = uViewProj * vec4(aPos, 1.0); }
"""

    val FLOOR_FS = PRECISION + """
uniform vec4 uColor;
void main() { gl_FragColor = uColor; }
"""

    /** v59 C4 gölge maskesi: katmanın karışım moduna göre gölge gücü. */
    val SHADOW_FS = PRECISION + """
uniform float uK;
void main() { gl_FragColor = vec4(uK); }
"""
}
