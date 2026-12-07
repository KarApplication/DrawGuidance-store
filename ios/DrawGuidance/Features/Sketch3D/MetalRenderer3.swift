import Foundation
import Metal
import MetalKit
import SwiftUI

/// v56 3B Çizim'in ekran kartı çizicisi (Android `GlRenderer3` karşılığı, sade): izdüşüm ve yüz ışığı işlemcide
/// (`View3` ile, yazılım çiziciyle aynı açı), üçgenleme ve derinlik sınaması Metal'de. Cisimler düz gölgeli, çizgiler
/// nokta başına kalınlıklı şerit ve yuvarlak eklemlerle; saydam çizgiler ayrı geçişte karıştırılır.
/// Metal açılamazsa ([MetalRenderer3.init] nil) yazılım çiziciye (`Renderer3D`) düşülür.
final class MetalRenderer3 {
    /// Köşe başına 7 sayı: konum (NDC x, y, derinlik) ve renk (r, g, b, a).
    static let FLOATS_PER_VERTEX = 7

    private static let SHADER = """
    #include <metal_stdlib>
    using namespace metal;
    struct Vtx { packed_float3 pos; packed_float4 color; };
    struct Out { float4 position [[position]]; float4 color; };
    vertex Out sk3_vertex(const device Vtx* v [[buffer(0)]], uint vid [[vertex_id]]) {
        Out o;
        o.position = float4(float3(v[vid].pos), 1.0);
        o.color = float4(v[vid].color);
        return o;
    }
    fragment float4 sk3_fragment(Out in [[stage_in]]) { return in.color; }

    // v59 C1 3B fırça çizgisi (Android GLES `STROKE_FS` ile aynı formüller): kenar sertliği, ıslak/yanık kenar, doku, malzeme
    struct SVtx { packed_float3 pos; packed_float4 color; packed_float2 local; packed_float2 guv; packed_float4 look; packed_float4 light; packed_float4 mat; };
    struct SOut { float4 position [[position]]; float4 color; float2 local; float2 guv; float4 look; float4 light; float4 mat; };
    struct SUni { float amb; float inten; float premul; float pad; };
    vertex SOut sk3_stroke_vertex(const device SVtx* v [[buffer(0)]], uint vid [[vertex_id]]) {
        SOut o;
        o.position = float4(float3(v[vid].pos), 1.0);
        o.color = float4(v[vid].color);
        o.local = float2(v[vid].local);
        o.guv = float2(v[vid].guv);
        o.look = float4(v[vid].look);
        o.light = float4(v[vid].light);
        o.mat = float4(v[vid].mat);
        return o;
    }
    float sk3_radial(float2 p, float shape) {
        if (shape < 0.5) return abs(p.y);
        if (shape < 1.5) return length(p);
        if (shape < 2.5) return max(length(float2(p.x, p.y - 0.75)), length(float2(p.x, p.y + 0.75))) / 1.25;
        float a = atan2(p.y, p.x) + 1.5707963;
        float f = fract(a * 5.0 / 6.2831853);
        return length(p) / (0.45 + 0.55 * abs(f - 0.5) * 2.0);
    }
    fragment float4 sk3_stroke_fragment(SOut in [[stage_in]], constant SUni& u [[buffer(0)]],
                                        texture2d_array<float> grain [[texture(0)]], sampler smp [[sampler(0)]]) {
        float v = sk3_radial(in.local, in.look.w);
        if (v > 1.0) discard_fragment();
        float hard = in.look.x;
        float f = hard >= 0.999 ? 1.0 : 1.0 - smoothstep(min(hard, 0.995), 1.0, v);
        float wet = in.look.y;
        if (wet > 0.0) f *= (1.0 - 0.55 * wet) + 0.55 * wet * smoothstep(0.35, 0.95, v);
        float a = in.color.a * f;
        if (in.mat.x > 0.5) {
            float g = grain.sample(smp, in.guv, uint(in.mat.x - 0.5)).r;
            a *= 1.0 - in.mat.y * (1.0 - g);
        }
        if (a <= 0.002) discard_fragment();
        float3 c = in.color.rgb;
        if (in.look.z > 0.0) c *= 1.0 - 0.45 * in.look.z * smoothstep(0.5, 1.0, v);
        float m = in.mat.z;
        if (m > 0.5) {
            float gl = clamp(in.mat.w, 0.0, 1.0);
            float k = 0.4 + 0.6 * gl;
            float specK = 0.0; float specExp = 1.0; float diffK = 1.0;
            if (m > 1.5 && m < 2.5) { specK = 0.25 * k; specExp = 8.0 + 16.0 * gl; }
            else if (m > 2.5 && m < 3.5) { specK = 0.6 * k; specExp = 24.0 + 72.0 * gl; }
            else if (m > 3.5) { specK = 0.9 * k; specExp = 16.0 + 48.0 * gl; diffK = 0.6; }
            float vs = clamp(in.local.y, -1.0, 1.0);
            float q = sqrt(max(0.0, 1.0 - vs * vs));
            float ndl = in.light.x * vs + in.light.y * q;
            float ndh = in.light.z * vs + in.light.w * q;
            float diff = (u.amb + (1.0 - u.amb) * max(ndl, 0.0) * u.inten) * diffK;
            float spec = specK > 0.0 ? specK * pow(max(ndh, 0.0), specExp) : 0.0;
            c = clamp(c * diff + spec * (m > 3.5 ? c : float3(1.0)), 0.0, 1.0);
        }
        a = min(a, 1.0);
        return u.premul > 0.5 ? float4(c * a, a) : float4(c, a);
    }
    """

    /// v59 çizgi köşesi: konum (3), renk (4), yerel (2), doku (2), görünüş (4: sertlik, ıslak, yanık, şekil),
    /// ışık (4: S·L, T·L, S·H, T·H), malzeme (4: doku sırası, doku derinliği, malzeme, parlaklık).
    static let STROKE_FLOATS = 23

    /// v59 çizim çağrısı başına bir çizgi (karışım modu, saydamlık ve sır şablonuyla).
    struct StrokeDraw {
        var verts: [Float]
        var mode: Int
        var translucent: Bool
        var glaze: Bool
    }

    let device: MTLDevice
    private let queue: MTLCommandQueue
    private let pipeline: MTLRenderPipelineState
    /// v58 B6.2 karışım modlarının boru hatları (önçarpımlı renkle): Çarp, Ekran, Ekle.
    private let blendPipelines: [Int: MTLRenderPipelineState]
    private let depthWrite: MTLDepthStencilState
    private let depthRead: MTLDepthStencilState
    /// v59 C1 çizgi boru hatları (karışım moduna göre) ve sır çizgisi için şablonlu derinlik durumu.
    private let strokePipelines: [Int: MTLRenderPipelineState]
    private let glazeState: MTLDepthStencilState
    private let grainTexture: MTLTexture?
    private let grainSampler: MTLSamplerState?
    static let DEPTH_FORMAT: MTLPixelFormat = .depth32Float_stencil8
    let sampleCount: Int

    init?(pixelFormat: MTLPixelFormat = .bgra8Unorm, sampleCount: Int = 4) {
        guard let device = MTLCreateSystemDefaultDevice(), let queue = device.makeCommandQueue() else { return nil }
        self.device = device
        self.queue = queue
        let samples = device.supportsTextureSampleCount(sampleCount) ? sampleCount : 1
        self.sampleCount = samples
        do {
            let lib = try device.makeLibrary(source: Self.SHADER, options: nil)
            let d = MTLRenderPipelineDescriptor()
            d.vertexFunction = lib.makeFunction(name: "sk3_vertex")
            d.fragmentFunction = lib.makeFunction(name: "sk3_fragment")
            d.colorAttachments[0].pixelFormat = pixelFormat
            d.colorAttachments[0].isBlendingEnabled = true
            d.colorAttachments[0].rgbBlendOperation = .add
            d.colorAttachments[0].alphaBlendOperation = .add
            d.colorAttachments[0].sourceRGBBlendFactor = .sourceAlpha
            d.colorAttachments[0].destinationRGBBlendFactor = .oneMinusSourceAlpha
            d.colorAttachments[0].sourceAlphaBlendFactor = .one
            d.colorAttachments[0].destinationAlphaBlendFactor = .oneMinusSourceAlpha
            d.depthAttachmentPixelFormat = Self.DEPTH_FORMAT
            d.stencilAttachmentPixelFormat = Self.DEPTH_FORMAT
            d.rasterSampleCount = samples
            pipeline = try device.makeRenderPipelineState(descriptor: d)
            // Çarp = alt × (1 − a + a·kaynak), Ekran = alt + a·kaynak·(1 − alt), Ekle = alt + a·kaynak
            let modes: [(Int, MTLBlendFactor, MTLBlendFactor)] = [
                (Layer3.BLEND_MULTIPLY, .destinationColor, .oneMinusSourceAlpha),
                (Layer3.BLEND_SCREEN, .oneMinusDestinationColor, .one),
                (Layer3.BLEND_ADD, .one, .one),
            ]
            var bp: [Int: MTLRenderPipelineState] = [:]
            for (mode, src, dst) in modes {
                d.colorAttachments[0].sourceRGBBlendFactor = src
                d.colorAttachments[0].destinationRGBBlendFactor = dst
                bp[mode] = try device.makeRenderPipelineState(descriptor: d)
            }
            blendPipelines = bp
            // v59 çizgi boru hatları: Normal (önçarpımsız) ve karışım modları (önçarpımlı, parçalarınkiyle aynı katsayılar)
            d.vertexFunction = lib.makeFunction(name: "sk3_stroke_vertex")
            d.fragmentFunction = lib.makeFunction(name: "sk3_stroke_fragment")
            var sp: [Int: MTLRenderPipelineState] = [:]
            d.colorAttachments[0].sourceRGBBlendFactor = .sourceAlpha
            d.colorAttachments[0].destinationRGBBlendFactor = .oneMinusSourceAlpha
            sp[Layer3.BLEND_NORMAL] = try device.makeRenderPipelineState(descriptor: d)
            for (mode, src, dst) in modes {
                d.colorAttachments[0].sourceRGBBlendFactor = src
                d.colorAttachments[0].destinationRGBBlendFactor = dst
                sp[mode] = try device.makeRenderPipelineState(descriptor: d)
            }
            strokePipelines = sp
        } catch {
            AppLog.e("Metal3D", "Metal çizici kurulamadı", error)
            return nil
        }
        let w = MTLDepthStencilDescriptor()
        w.depthCompareFunction = .lessEqual
        w.isDepthWriteEnabled = true
        let r = MTLDepthStencilDescriptor()
        r.depthCompareFunction = .lessEqual
        r.isDepthWriteEnabled = false
        // v59 C1.5 sır: çizgi şablona kendi değerini yazar; aynı değerli pikselde ikinci kez çizilmez (koyulaşmaz)
        let g = MTLDepthStencilDescriptor()
        g.depthCompareFunction = .lessEqual
        g.isDepthWriteEnabled = false
        let st = MTLStencilDescriptor()
        st.stencilCompareFunction = .notEqual
        st.depthStencilPassOperation = .replace
        st.readMask = 0xFF
        st.writeMask = 0xFF
        g.frontFaceStencil = st
        g.backFaceStencil = st
        guard let dw = device.makeDepthStencilState(descriptor: w), let dr = device.makeDepthStencilState(descriptor: r),
              let gs = device.makeDepthStencilState(descriptor: g) else { return nil }
        depthWrite = dw
        depthRead = dr
        glazeState = gs
        (grainTexture, grainSampler) = Self.makeGrain(device, queue)
    }

    /// v59 C1.2 doku karoları tek doku dizisinde (döşenen, mipmap'li).
    private static func makeGrain(_ device: MTLDevice, _ queue: MTLCommandQueue) -> (MTLTexture?, MTLSamplerState?) {
        let size = Grain3.SIZE
        let td = MTLTextureDescriptor()
        td.textureType = .type2DArray
        td.pixelFormat = .r8Unorm
        td.width = size
        td.height = size
        td.arrayLength = Grain3.COUNT
        td.mipmapLevelCount = Int(log2(Double(size))) + 1
        td.usage = .shaderRead
        guard let tex = device.makeTexture(descriptor: td) else { return (nil, nil) }
        for g in 1...Grain3.COUNT {
            let bytes = Grain3.tile(g).map { UInt8(min(max(Int($0 * 255 + 0.5), 0), 255)) }
            bytes.withUnsafeBytes { raw in
                tex.replace(region: MTLRegionMake2D(0, 0, size, size), mipmapLevel: 0, slice: g - 1, withBytes: raw.baseAddress!,
                            bytesPerRow: size, bytesPerImage: size * size)
            }
        }
        if let cmd = queue.makeCommandBuffer(), let blit = cmd.makeBlitCommandEncoder() {
            blit.generateMipmaps(for: tex)
            blit.endEncoding()
            cmd.commit()
        }
        let sd = MTLSamplerDescriptor()
        sd.minFilter = .linear
        sd.magFilter = .linear
        sd.mipFilter = .linear
        sd.sAddressMode = .repeat
        sd.tAddressMode = .repeat
        return (tex, device.makeSamplerState(descriptor: sd))
    }

    /// Sahne: köşeler (opak ve saydam) ve arka plan rengi.
    struct Scene {
        /// v58 A1.5 zemindeki yumuşak gölge (cisimlerden önce, derinliğe yazmadan).
        var shadow: [Float] = []
        var opaque: [Float] = []
        var transparent: [Float] = []
        /// v58 B6.2 Normal dışı karışım modlu katmanların köşeleri (renk önçarpımlı), moda göre.
        var blended: [Int: [Float]] = [:]
        /// v59 C1 fırça çizgileri (sırayla; opaklar saydamlardan önce çizilir).
        var strokes: [StrokeDraw] = []
        var ambient: Float = 0.38
        var intensity: Float = 1
        var clear: MTLClearColor = MTLClearColor(red: 1, green: 1, blue: 1, alpha: 1)
    }

    /// Karede çizer; hata olursa false (çağıran yazılım çiziciye düşer).
    @discardableResult
    func draw(_ scene: Scene, in view: MTKView) -> Bool {
        guard let pass = view.currentRenderPassDescriptor, let drawable = view.currentDrawable,
              let cmd = queue.makeCommandBuffer() else { return false }
        pass.colorAttachments[0].clearColor = scene.clear
        pass.colorAttachments[0].loadAction = .clear
        pass.depthAttachment.clearDepth = 1
        pass.depthAttachment.loadAction = .clear
        pass.stencilAttachment.clearStencil = 0
        pass.stencilAttachment.loadAction = .clear
        guard let enc = cmd.makeRenderCommandEncoder(descriptor: pass) else { return false }
        enc.setRenderPipelineState(pipeline)
        enc.setCullMode(.none)
        func submit(_ v: [Float], _ depth: MTLDepthStencilState) {
            let n = v.count / Self.FLOATS_PER_VERTEX
            guard n >= 3 else { return }
            enc.setDepthStencilState(depth)
            let bytes = v.count * MemoryLayout<Float>.stride
            if bytes <= 4096 {
                v.withUnsafeBytes { enc.setVertexBytes($0.baseAddress!, length: bytes, index: 0) }
            } else if let buf = v.withUnsafeBytes({ device.makeBuffer(bytes: $0.baseAddress!, length: bytes, options: .storageModeShared) }) {
                enc.setVertexBuffer(buf, offset: 0, index: 0)
            } else { return }
            enc.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: n - n % 3)
        }
        submit(scene.shadow, depthRead)
        submit(scene.opaque, depthWrite)
        // v59 C1 fırça çizgileri: önce opaklar (derinliğe yazar), saydam parçalardan sonra yarı saydamlar
        func submitStroke(_ st: StrokeDraw, _ ref: UInt32) {
            let n = st.verts.count / Self.STROKE_FLOATS
            guard n >= 3, let p = strokePipelines[st.mode] ?? strokePipelines[Layer3.BLEND_NORMAL] else { return }
            enc.setRenderPipelineState(p)
            enc.setDepthStencilState(!st.translucent ? depthWrite : st.glaze ? glazeState : depthRead)
            if st.glaze { enc.setStencilReferenceValue(ref) }
            var u: (Float, Float, Float, Float) = (scene.ambient, scene.intensity, st.mode == Layer3.BLEND_NORMAL ? 0 : 1, 0)
            enc.setFragmentBytes(&u, length: MemoryLayout<Float>.stride * 4, index: 0)
            if let t = grainTexture { enc.setFragmentTexture(t, index: 0) }
            if let smp = grainSampler { enc.setFragmentSamplerState(smp, index: 0) }
            let bytes = st.verts.count * MemoryLayout<Float>.stride
            if bytes <= 4096 {
                st.verts.withUnsafeBytes { enc.setVertexBytes($0.baseAddress!, length: bytes, index: 0) }
            } else if let buf = st.verts.withUnsafeBytes({ device.makeBuffer(bytes: $0.baseAddress!, length: bytes, options: .storageModeShared) }) {
                enc.setVertexBuffer(buf, offset: 0, index: 0)
            } else { return }
            enc.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: n - n % 3)
        }
        for st in scene.strokes where !st.translucent { submitStroke(st, 0) }
        enc.setRenderPipelineState(pipeline)
        submit(scene.transparent, depthRead)
        var ref: UInt32 = 0
        for st in scene.strokes where st.translucent {
            if st.glaze { ref = ref % 255 + 1 }
            submitStroke(st, ref)
        }
        enc.setRenderPipelineState(pipeline)
        for mode in [Layer3.BLEND_MULTIPLY, Layer3.BLEND_SCREEN, Layer3.BLEND_ADD] {
            guard let v = scene.blended[mode], let p = blendPipelines[mode] else { continue }
            enc.setRenderPipelineState(p)
            submit(v, depthRead)
        }
        enc.endEncoding()
        cmd.present(drawable)
        cmd.commit()
        return true
    }

    // MARK: sahne kurma (saf; testlerde sınanır)

    /// Modelin ekran köşeleri: cisimler düz gölgeli üçgenler, çizgiler kalınlıklı şeritler. [selected] cisimler vurgulanır.
    static func build(_ model: Model3D, _ view: View3, selected: Set<String> = [], highlight: Int32 = Int32(bitPattern: 0xFF2F_80ED),
                      lineScale: Float = 1, style: Int = RenderStyle.SOFT, shadow: Bool? = nil) -> Scene {
        var sc = Scene()
        if shadow ?? model.scene.shadow { sc.shadow = shadowVertices(model, view) }
        let w = Float(max(view.width, 1)), h = Float(max(view.height, 1))
        let light = model.scene.light
        let ldir = light.direction.normalized()
        let ambient = light.ambient.coerceIn(0, 1)
        // v58 B6.1 ek ışıklar, pozlama ve parlaklık sınırı
        let extras = Lighting3.extras(model.scene)
        let studio = Lighting3.studio(model.scene)
        let exposure = model.scene.exposure
        func lit(_ x: Float) -> Float { studio ? Lighting3.cap(x * exposure) : min(1, x) }
        /// v58 B6.2 karışım modlu köşeler: renk örtücülükle önçarpılır.
        func blendedAppend(_ mode: Int, _ vs: [Float]) {
            var v = vs
            var i = 0
            while i + 6 < v.count { let a = v[i + 6]; v[i + 3] *= a; v[i + 4] *= a; v[i + 5] *= a; i += Self.FLOATS_PER_VERTEX }
            sc.blended[mode, default: []] += v
        }
        // Derinlik ölçeği: sahnenin boyuna göre (kamera ekseninde zc büyüdükçe yakın)
        var radius: Float = 4
        if let b = ModelEdit.modelBounds(model) { radius = max(radius, b.radius * 4 + (b.center - model.camera.target).length * 2) }
        func depth(_ zc: Float) -> Float { (0.5 - zc / (2 * radius)).coerceIn(0.0005, 0.9995) }
        var s = [Float](repeating: 0, count: 4)
        var out = [Float](repeating: 0, count: 3)

        // v59 C4 dolu zemin (yazılım çizicideki renk; derinlik yazar)
        if model.scene.floorGrid && model.scene.ground {
            sc.opaque += floorVertices(model, view, depth: depth)
        }

        for part in model.parts where part.visible {
            let t = Transform3.of(part)
            let mesh = part.mesh
            let fn = mesh.faceNormals
            let tris = mesh.triangles
            let isSel = selected.contains(part.id)
            let mode = model.blendOf(part.layer)
            for f in 0..<mesh.faceCount {
                let mat = part.materialOf(f)
                t.normal(fn[3 * f], fn[3 * f + 1], fn[3 * f + 2], &out, 0)
                let n = V3(out[0], out[1], out[2])
                let lambert = abs(n.dot(ldir))
                let shade0 = ambient + (1 - ambient) * lambert * light.intensity
                var er: Float = 0, eg: Float = 0, eb: Float = 0
                for e in extras {
                    let d = abs(n.dot(e.dir)) * (1 - ambient)
                    er += d * e.r; eg += d * e.g; eb += d * e.b
                }
                let toon = style == RenderStyle.TOON
                // v56 aşama 12 toon: ışık üç banda yuvarlanır; sadece çizgi: yüzeyler beyaz
                let shade = toon ? RenderStyle.toonBand(shade0 + (er + eg + eb) / 3) : shade0
                var (r, g, b, _) = style == RenderStyle.LINES && mat.kind != .GLOW ? (Float(1) / max(shade, 0.05), Float(1) / max(shade, 0.05), Float(1) / max(shade, 0.05), Float(1)) : rgba(mat.color)
                if isSel { let (hr, hg, hb, _) = rgba(highlight); r = r * 0.6 + hr * 0.4; g = g * 0.6 + hg * 0.4; b = b * 0.6 + hb * 0.4 }
                let glow = mat.kind == .GLOW
                let k: Float = glow ? 1.05 : shade
                let extra = !glow && !toon && style != RenderStyle.LINES
                let col = glow || style == RenderStyle.LINES
                    ? (min(1, r * k), min(1, g * k), min(1, b * k), mat.opacity.coerceIn(0, 1))
                    : (lit(r * (k + (extra ? er : 0))), lit(g * (k + (extra ? eg : 0))), lit(b * (k + (extra ? eb : 0))), mat.opacity.coerceIn(0, 1))
                let face = mesh.faces[f]
                let tri = tris[f]
                let toTransparent = mat.transparent
                var i = 0
                while i + 2 < tri.count {
                    var ok = true
                    var vs: [Float] = []
                    vs.reserveCapacity(21)
                    for k3 in 0..<3 {
                        let vi = face[tri[i + k3]]
                        let p = t.apply(mesh.vertex(vi))
                        view.project(p.x, p.y, p.z, &s)
                        if s[3] <= 0 { ok = false; break }
                        vs += [s[0] / w * 2 - 1, 1 - s[1] / h * 2, depth(s[2]), col.0, col.1, col.2, col.3]
                    }
                    if ok {
                        if mode != Layer3.BLEND_NORMAL { blendedAppend(mode, vs) }
                        else if toTransparent { sc.transparent += vs } else { sc.opaque += vs }
                    }
                    i += 3
                }
            }
        }

        if style != RenderStyle.SOFT { sc.opaque += inkEdges(model, view, lineScale: lineScale, depth: depth) }

        // v59 C1 fırça çizgileri: şerit (sivri birleşim, kare uç) ya da damgalar; GLES ile aynı görünüm
        sc.ambient = ambient
        sc.intensity = light.intensity
        for st in model.strokes where st.count > 0 {
            if let d = strokeDraw(st, model, view, lineScale: lineScale, depth: depth) { sc.strokes.append(d) }
        }
        let bg = model.scene.background
        if bg != 0 {
            let (r, g, b, _) = rgba(bg)
            sc.clear = MTLClearColor(red: Double(r), green: Double(g), blue: Double(b), alpha: 1)
        }
        return sc
    }

    /// v59 C1 bir fırça çizgisinin köşeleri (ekran koordinatlarında kurulur; görünüş köşede, formüller gölgelendiricide).
    /// v59 C4 dolu zeminin üçgenleri (8×8 parça; kameranın arkasında kalanlar atlanır).
    static func floorVertices(_ model: Model3D, _ view: View3, depth: (Float) -> Float) -> [Float] {
        var minY = Float.infinity
        var box: Box3?
        for p in model.parts where p.visible && p.mesh.vertexCount > 0 { let b = ModelEdit.worldBounds(p); box = box?.union(b) ?? b; minY = min(minY, b.min.y) }
        for st in model.strokes { for i in 0..<st.count { minY = min(minY, st.points[3 * i + 1]) } }
        let groundY: Float = minY.isFinite ? min(0, minY) : 0
        let size = Lighting3.floorSize(box.map { max($0.radius, 0.25) } ?? 1)
        let (r, g, b, _) = rgba(Int32(bitPattern: Renderer3D.floorColor(model, view)))
        let w = Float(max(view.width, 1)), h = Float(max(view.height, 1))
        var out: [Float] = []
        var s = [Float](repeating: 0, count: 4)
        let n = 8
        let st = 2 * size / Float(n)
        for gy in 0..<n { for gx in 0..<n {
            let x0 = -size + Float(gx) * st, z0 = -size + Float(gy) * st
            let quad: [[Float]] = [[x0, z0], [x0 + st, z0], [x0 + st, z0 + st], [x0, z0 + st]]
            for t in [[0, 1, 2], [0, 2, 3]] {
                var vs: [Float] = []
                var ok = true
                for c in 0..<3 {
                    let q = quad[t[c]]
                    view.project(q[0], groundY, q[1], &s)
                    if s[3] <= 0 { ok = false; break }
                    vs += [s[0] / w * 2 - 1, 1 - s[1] / h * 2, depth(s[2]), r, g, b, 1]
                }
                if ok { out += vs }
            }
        } }
        return out
    }

    static func strokeDraw(_ st: Stroke3, _ model: Model3D, _ view: View3, lineScale: Float, depth: (Float) -> Float) -> StrokeDraw? {
        let look = StrokeLook3.of(st)
        let normal = st.facing == Stroke3.FACING_PLANE ? Stroke3Geom.planeNormal(st.points, st.plane) : nil
        let mode = model.blendOf(st.layer)
        let soft = look.hardness < 0.999 || look.grain != Grain3.NONE || look.wetEdge > 0
        let translucent = st.opacity < 0.995 || st.opacities != nil || mode != Layer3.BLEND_NORMAL || soft
        let w = Float(max(view.width, 1)), h = Float(max(view.height, 1))
        let L = model.scene.light.direction.normalized()
        let n = st.count
        let P = st.points
        let axes: (V3, V3)? = look.grainMode == Grain3.PLANE
            ? Grain3.planeAxes(normal ?? Stroke3Geom.planeNormal(st.points, st.plane) ?? V3(0, 0, 1)) : nil
        func toEye(_ p: V3) -> V3 { view.perspective ? (view.eye - p).normalized() : view.toViewer }
        let gIndex: Float = look.grain == Grain3.NONE ? 0 : Float(look.grain)
        var out: [Float] = []
        var s4 = [Float](repeating: 0, count: 4)
        // Köşe: ekran (x, y), derinlik, renk, yerel, doku koordinatı, ışık
        func vert(_ x: Float, _ y: Float, _ z: Float, _ c: Int32, _ o: Float, _ lx: Float, _ ly: Float, _ gu: Float, _ gv: Float,
                  _ shape: Float, _ lt: [Float]) {
            let (r, g, b, _) = rgba(c)
            // Tek tek (Swift tür denetimi uzun dizi ifadesinde zaman aşımına uğramasın)
            let nx: Float = x / w * 2 - 1
            let ny: Float = 1 - y / h * 2
            let a: Float = min(max(o, 0), 1)
            let mat = Float(look.material)
            out.append(nx); out.append(ny); out.append(z)
            out.append(r); out.append(g); out.append(b); out.append(a)
            out.append(lx); out.append(ly); out.append(gu); out.append(gv)
            out.append(look.hardness); out.append(look.wetEdge); out.append(look.burntEdge); out.append(shape)
            out.append(lt[0]); out.append(lt[1]); out.append(lt[2]); out.append(lt[3])
            out.append(gIndex); out.append(look.grainDepth); out.append(mat); out.append(look.gloss)
        }
        func grainUv(_ arc: Float, _ side: Float, _ world: V3, _ sx: Float, _ sy: Float) -> (Float, Float) {
            switch look.grainMode {
            case Grain3.PLANE: return Stroke3Geom.planeUv(world, axes!, look.grainScale)
            case Grain3.SCREEN: return Stroke3Geom.screenUv(sx, sy, look.grainScale)
            default: return Stroke3Geom.movingUv(arc, side, st.width, look.grainScale)
            }
        }
        func lightTerms(_ sv: V3, _ e: V3) -> [Float] { Material3.terms(sv, e, L, e) }
        let stamped = look.stamped || n == 1
        if stamped {
            let sl = look.stamped ? look : StrokeLook3(hardness: look.hardness, stamp: Stamp3.DOT)
            let stamps = Stroke3Geom.stamps(st, sl)
            let shape = Float(sl.stampKind)
            let cxs: [Float] = [-1, 1, 1, -1, 1, -1], cys: [Float] = [-1, -1, 1, -1, 1, 1]
            for j in 0..<stamps.count {
                let c = V3(stamps.pos[3 * j], stamps.pos[3 * j + 1], stamps.pos[3 * j + 2])
                let dir = V3(stamps.dir[3 * j], stamps.dir[3 * j + 1], stamps.dir[3 * j + 2])
                let size = stamps.size[j], rot = stamps.rot[j]
                view.project(c.x, c.y, c.z, &s4)
                guard s4[3] > 0 else { continue }
                let e = toEye(c)
                let lt: [Float]
                var corners: [(Float, Float, Float, V3)] = []
                if let nrm = normal {
                    lt = lightTerms(V3(0, 0, 0), nrm.dot(e) < 0 ? -nrm : nrm)
                    var e1 = dir - nrm * nrm.dot(dir)
                    e1 = e1.dot(e1) > 1e-12 ? e1.normalized() : nrm.cross(abs(nrm.y) > 0.9 ? V3(1, 0, 0) : V3(0, 1, 0)).normalized()
                    let e2 = nrm.cross(e1)
                    let a1 = e1 * cos(rot) + e2 * sin(rot), a2 = e2 * cos(rot) - e1 * sin(rot)
                    for k in 0..<6 {
                        let p = c + (a1 * cxs[k] + a2 * cys[k]) * (0.5 * size)
                        view.project(p.x, p.y, p.z, &s4)
                        corners.append((s4[0], s4[1], depth(s4[2]) - 0.0008, p))
                    }
                } else {
                    lt = lightTerms(e.cross(dir).normalized(), e)
                    let cx = s4[0], cy = s4[1], cz = depth(s4[2]) - 0.0008
                    let r = max(0.6, size * 0.5 * view.scale * s4[3] * lineScale)
                    view.project(c.x + dir.x * size, c.y + dir.y * size, c.z + dir.z * size, &s4)
                    var ux = s4[0] - cx, uy = -(s4[1] - cy)
                    let ul = (ux * ux + uy * uy).squareRoot()
                    if ul > 1e-5 { ux /= ul; uy /= ul } else { ux = 1; uy = 0 }
                    let cr = cos(rot), sr = sin(rot)
                    let a1x: Float = ux * cr - uy * sr
                    let a1y: Float = ux * sr + uy * cr
                    let a2x = -a1y, a2y = a1x
                    for k in 0..<6 {
                        let ox: Float = (a1x * cxs[k] + a2x * cys[k]) * r
                        let oy: Float = (a1y * cxs[k] + a2y * cys[k]) * r
                        corners.append((cx + ox, cy - oy, cz, c))
                    }
                }
                for k in 0..<6 {
                    let q = corners[k]
                    var gu: Float, gv: Float
                    if look.grainMode == Grain3.MOVING {
                        let tile: Float = max(4 * look.grainScale * st.width, 1e-5)
                        let along: Float = stamps.arc[j] + cxs[k] * 0.5 * size
                        gu = along / tile
                        gv = (cys[k] * 0.5 + 0.5) / (4 * look.grainScale)
                    } else {
                        (gu, gv) = grainUv(stamps.arc[j], cys[k], q.3, q.0, q.1)
                    }
                    vert(q.0, q.1, q.2, stamps.color[j], stamps.opacity[j], cxs[k], cys[k], gu, gv, shape, lt)
                }
            }
        } else {
            let arcs = Dynamics3.arcLengths(P)
            // Örnek başına iki kenar köşesi: (ekran x, y, derinlik, dünya) ve ışık
            var left: [(Float, Float, Float, V3)?] = [], right: [(Float, Float, Float, V3)?] = []
            var lts: [[Float]] = []
            func wp(_ i: Int) -> V3 { V3(P[3 * i], P[3 * i + 1], P[3 * i + 2]) }
            var scr: [(Float, Float, Float, Float)] = []
            for i in 0..<n {
                view.project(P[3 * i], P[3 * i + 1], P[3 * i + 2], &s4)
                scr.append((s4[0], s4[1], depth(s4[2]) - 0.0008, s4[3]))
            }
            for i in 0..<n {
                let p = wp(i), e = toEye(p)
                let hasPrev = i > 0, hasNext = i < n - 1
                let d0 = hasPrev ? p - wp(i - 1) : V3(0, 0, 0), d1 = hasNext ? wp(i + 1) - p : V3(0, 0, 0)
                let n0 = d0.dot(d0) > 1e-14 ? d0.normalized() : V3(0, 0, 0), n1 = d1.dot(d1) > 1e-14 ? d1.normalized() : V3(0, 0, 0)
                var tw = n0 + n1
                if tw.dot(tw) < 1e-8 { tw = n1.dot(n1) > 0 ? n1 : (n0.dot(n0) > 0 ? n0 : V3(1, 0, 0)) }
                tw = tw.normalized()
                let hwW = st.widthAt(i) * 0.5
                let q = scr[i]
                guard q.3 > 0 else { left.append(nil); right.append(nil); lts.append([0, 0, 0, 0]); continue }
                if let nrm = normal {
                    let seg = n1.dot(n1) > 0 ? n1 : (n0.dot(n0) > 0 ? n0 : tw)
                    var sw = nrm.cross(tw); sw = sw.dot(sw) > 1e-12 ? sw.normalized() : V3(0, 1, 0)
                    var sp = nrm.cross(seg); sp = sp.dot(sp) > 1e-12 ? sp.normalized() : sw
                    let miter = 1 / max(sw.dot(sp), 0.5)
                    var a = p + sw * (hwW * miter), b = p - sw * (hwW * miter)
                    if !hasPrev { a = a - tw * hwW; b = b - tw * hwW }
                    if !hasNext { a = a + tw * hwW; b = b + tw * hwW }
                    view.project(a.x, a.y, a.z, &s4); let pa = (s4[0], s4[1], depth(s4[2]) - 0.0008, a)
                    view.project(b.x, b.y, b.z, &s4); let pb = (s4[0], s4[1], depth(s4[2]) - 0.0008, b)
                    left.append(pb); right.append(pa)
                    lts.append(lightTerms(V3(0, 0, 0), nrm.dot(e) < 0 ? -nrm : nrm))
                } else {
                    // Ekranda (yukarı-y) sivri birleşim
                    func dirTo(_ j: Int) -> (Float, Float)? {
                        let o = scr[j]
                        guard o.3 > 0 else { return nil }
                        let dx = o.0 - q.0, dy = -(o.1 - q.1)
                        let l = (dx * dx + dy * dy).squareRoot()
                        return l > 1e-4 ? (dx / l, dy / l) : nil
                    }
                    let t1 = hasNext ? dirTo(i + 1) : nil
                    let tb = hasPrev ? dirTo(i - 1) : nil
                    let t0: (Float, Float)? = tb.map { (-$0.0, -$0.1) }
                    let t0x: Float = t0?.0 ?? 0, t0y: Float = t0?.1 ?? 0, t1x: Float = t1?.0 ?? 0, t1y: Float = t1?.1 ?? 0
                    var tx: Float = t0x + t1x, ty: Float = t0y + t1y
                    var tl = (tx * tx + ty * ty).squareRoot()
                    if tl < 1e-4 { let f = t1 ?? t0 ?? (1, 0); tx = f.0; ty = f.1; tl = 1 }
                    tx /= tl; ty /= tl
                    let nx = -ty, ny = tx
                    let sg = t1 ?? t0 ?? (tx, ty)
                    let dotN: Float = nx * -sg.1 + ny * sg.0
                    let miter: Float = 1 / max(dotN, 0.5)
                    let hw = max(0.6, hwW * view.scale * q.3 * lineScale)
                    var ox = nx * hw * miter, oy = ny * hw * miter
                    var ex: Float = 0, ey: Float = 0
                    if !hasPrev || t0 == nil { ex -= tx * hw; ey -= ty * hw }
                    if !hasNext || t1 == nil { ex += tx * hw; ey += ty * hw }
                    let ax = q.0 + ox + ex, ay = q.1 - (oy + ey)
                    ox = -ox; oy = -oy
                    let bx = q.0 + ox + ex, by = q.1 - (oy + ey)
                    left.append((bx, by, q.2, p)); right.append((ax, ay, q.2, p))
                    lts.append(lightTerms(e.cross(tw).normalized(), e))
                }
            }
            for i in 0..<(n - 1) {
                guard let l0 = left[i], let r0 = right[i], let l1 = left[i + 1], let r1 = right[i + 1] else { continue }
                func v(_ k: Int, _ side: Float, _ q: (Float, Float, Float, V3)) {
                    let (gu, gv) = grainUv(arcs[k], side, q.3, q.0, q.1)
                    let o = st.opacityAt(k)
                    vert(q.0, q.1, q.2, st.colorAt(k), o, 0, side, gu, gv, 0, lts[k])
                }
                v(i, -1, l0); v(i, 1, r0); v(i + 1, -1, l1)
                v(i, 1, r0); v(i + 1, 1, r1); v(i + 1, -1, l1)
            }
        }
        guard !out.isEmpty else { return nil }
        return StrokeDraw(verts: out, mode: mode, translucent: translucent, glaze: translucent && !look.accumulate)
    }

    /// v58 A1.5 Metal çizicide zemin gölgesi (Android `GlRenderer3` ve yazılım çiziciyle aynı görünüm): gölge maskesi
    /// küçük boyda (uzun kenar [maxSide] piksel) işlemcide hazırlanır (`Renderer3D.shadowMask`), ızgaranın köşe
    /// örtücülükleriyle üçgenlere çevrilir. Köşeler arasında renk yumuşak geçer; yalnız gölgeli hücreler çizilir.
    static func shadowVertices(_ model: Model3D, _ view: View3, maxSide: Int = 160) -> [Float] {
        let w = max(view.width, 1), h = max(view.height, 1)
        let f = Float(maxSide) / Float(max(w, h))
        let k = min(1, f)
        let mw = max(2, Int((Float(w) * k).rounded())), mh = max(2, Int((Float(h) * k).rounded()))
        let small = View3(view.camera, mw, mh, view.scale * Float(mw) / Float(w), view.centerX * Float(mw) / Float(w), view.centerY * Float(mh) / Float(h))
        guard let mask = Renderer3D.shadowMask(model, small) else { return [] }
        let strength = Renderer3D.shadowStrength(model)
        // Köşe (i, j) örtücülüğü: çevresindeki en çok 4 pikselin ortalaması
        func corner(_ i: Int, _ j: Int) -> Float {
            var sum: Float = 0, n: Float = 0
            for y in (j - 1)...j where y >= 0 && y < mh {
                for x in (i - 1)...i where x >= 0 && x < mw { sum += mask[y * mw + x]; n += 1 }
            }
            return n > 0 ? min(0.6, sum / n * strength) : 0
        }
        var a = [Float](repeating: 0, count: (mw + 1) * (mh + 1))
        for j in 0...mh { for i in 0...mw { a[j * (mw + 1) + i] = corner(i, j) } }
        let z: Float = 0.9999
        var out: [Float] = []
        func v(_ i: Int, _ j: Int) -> [Float] { [Float(i) / Float(mw) * 2 - 1, 1 - Float(j) / Float(mh) * 2, z, 0, 0, 0, a[j * (mw + 1) + i]] }
        for j in 0..<mh {
            for i in 0..<mw {
                let a00 = a[j * (mw + 1) + i], a10 = a[j * (mw + 1) + i + 1], a01 = a[(j + 1) * (mw + 1) + i], a11 = a[(j + 1) * (mw + 1) + i + 1]
                if max(a00, a10, a01, a11) <= 0.002 { continue }
                out += v(i, j); out += v(i + 1, j); out += v(i + 1, j + 1)
                out += v(i, j); out += v(i + 1, j + 1); out += v(i, j + 1)
            }
        }
        return out
    }

    /// v56 aşama 12 toon ve sadece çizgi tarzının mürekkep kenarları: açık kenarlar, keskin kıvrımlar ve siluet
    /// (komşu yüzlerden biri ekrana dönük, öteki değil) ekranda kalınlıklı şerit olarak, yüzeylerin biraz önünde.
    static func inkEdges(_ model: Model3D, _ view: View3, lineScale: Float, depth: (Float) -> Float) -> [Float] {
        var out: [Float] = []
        let w = Float(max(view.width, 1)), h = Float(max(view.height, 1))
        let (ir, ig, ib, _) = rgba(Int32(bitPattern: RenderStyle.INK))
        let half = max(0.8, 1.1 * lineScale)
        var s = [Float](repeating: 0, count: 4)
        for part in model.parts where part.visible {
            let t = Transform3.of(part)
            let mesh = part.mesh
            let n = mesh.pos.count / 3
            var scr = [Float](repeating: 0, count: n * 4)
            for i in 0..<n {
                let p = t.apply(mesh.vertex(i))
                view.project(p.x, p.y, p.z, &s)
                scr[4 * i] = s[0]; scr[4 * i + 1] = s[1]; scr[4 * i + 2] = depth(s[2]) - 0.0012; scr[4 * i + 3] = s[3]
            }
            // Yüzün ekrana dönüklüğü: izdüşen ilk üçgenin dolanım yönü
            func front(_ f: Int) -> Bool {
                let face = mesh.faces[f], tri = mesh.triangles[f]
                guard tri.count >= 3 else { return true }
                let a = face[tri[0]], b = face[tri[1]], c = face[tri[2]]
                let cross = (scr[4 * b] - scr[4 * a]) * (scr[4 * c + 1] - scr[4 * a + 1]) - (scr[4 * b + 1] - scr[4 * a + 1]) * (scr[4 * c] - scr[4 * a])
                return cross < 0
            }
            let fn = mesh.faceNormals
            let e = mesh.edges
            var i = 0
            while i + 3 < e.count {
                let va = e[i], vb = e[i + 1], f1 = e[i + 2], f2 = e[i + 3]
                i += 4
                var draw = f2 < 0
                if !draw {
                    let dot = fn[3 * f1] * fn[3 * f2] + fn[3 * f1 + 1] * fn[3 * f2 + 1] + fn[3 * f1 + 2] * fn[3 * f2 + 2]
                    draw = front(f1) != front(f2) || (dot < 0.82 && (!part.smooth || dot < 0.7))
                }
                guard draw, scr[4 * va + 3] > 0, scr[4 * vb + 3] > 0 else { continue }
                let ax = scr[4 * va], ay = scr[4 * va + 1], az = scr[4 * va + 2]
                let bx = scr[4 * vb], by = scr[4 * vb + 1], bz = scr[4 * vb + 2]
                let dx = bx - ax, dy = by - ay
                let len = (dx * dx + dy * dy).squareRoot()
                guard len > 1e-4 else { continue }
                let nx = -dy / len * half, ny = dx / len * half
                func v(_ x: Float, _ y: Float, _ z: Float) -> [Float] { [x / w * 2 - 1, 1 - y / h * 2, z, ir, ig, ib, 1] }
                let a1 = v(ax + nx, ay + ny, az), a2 = v(ax - nx, ay - ny, az), b1 = v(bx + nx, by + ny, bz), b2 = v(bx - nx, by - ny, bz)
                out += a1; out += a2; out += b1
                out += a2; out += b2; out += b1
            }
        }
        return out
    }

    /// ARGB tamsayıdan 0…1 bileşenler.
    static func rgba(_ c: Int32) -> (Float, Float, Float, Float) {
        let u = UInt32(bitPattern: c)
        return (Float(u >> 16 & 0xFF) / 255, Float(u >> 8 & 0xFF) / 255, Float(u & 0xFF) / 255, Float(u >> 24 & 0xFF) / 255)
    }
}

/// MTKView sarmalayıcı: sahne değişince bir kare çizer (sürekli döngü yok). Metal açılamazsa [onFail] çağrılır.
struct Metal3DView: UIViewRepresentable {
    let model: Model3D
    let selected: Set<String>
    let clear: Color
    let tick: Int
    var style: Int = RenderStyle.SOFT
    let onFail: () -> Void

    final class Coordinator: NSObject, MTKViewDelegate {
        var renderer: MetalRenderer3?
        var model: Model3D?
        var selected: Set<String> = []
        var style = RenderStyle.SOFT
        var clear = MTLClearColor(red: 1, green: 1, blue: 1, alpha: 1)
        var onFail: (() -> Void)?
        private var failed = false

        func mtkView(_ view: MTKView, drawableSizeWillChange size: CGSize) { view.setNeedsDisplay() }

        func draw(in view: MTKView) {
            guard let r = renderer, let m = model, !failed else { return }
            let w = Int(view.drawableSize.width), h = Int(view.drawableSize.height)
            guard w > 0, h > 0 else { return }
            // Çizici ekran noktasında çalışır; çizim yüzeyi piksel: ölçek görünüm ölçeğiyle aynı oranda büyür
            let v = View3.editor(m.camera, w, h)
            var sc = MetalRenderer3.build(m, v, selected: selected, lineScale: 1, style: style)
            if m.scene.background == 0 { sc.clear = clear }
            if !r.draw(sc, in: view) {
                failed = true
                let cb = onFail
                DispatchQueue.main.async { cb?() }
            }
        }
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MTKView {
        let v = MTKView()
        let c = context.coordinator
        guard let r = MetalRenderer3(pixelFormat: .bgra8Unorm, sampleCount: Budget3D.tier == .LOW ? 1 : 4) else {
            DispatchQueue.main.async { onFail() }
            return v
        }
        c.renderer = r
        v.device = r.device
        v.colorPixelFormat = .bgra8Unorm
        v.depthStencilPixelFormat = MetalRenderer3.DEPTH_FORMAT
        v.sampleCount = r.sampleCount
        v.enableSetNeedsDisplay = true
        v.isPaused = true
        v.framebufferOnly = true
        v.isUserInteractionEnabled = false
        // v56 K9: ilk kare çizilene dek siyah görünmesin (katman saydam, altında sahne rengi)
        v.backgroundColor = .clear
        v.isOpaque = false
        v.layer.isOpaque = false
        v.clearColor = MTLClearColor(red: 0.97, green: 0.965, blue: 0.95, alpha: 1)
        v.delegate = c
        return v
    }

    func updateUIView(_ v: MTKView, context: Context) {
        let c = context.coordinator
        c.model = model
        c.selected = selected
        c.style = style
        c.onFail = onFail
        let ui = UIColor(clear).resolvedColor(with: v.traitCollection)
        var r: CGFloat = 1, g: CGFloat = 1, b: CGFloat = 1, a: CGFloat = 1
        ui.getRed(&r, green: &g, blue: &b, alpha: &a)
        c.clear = MTLClearColor(red: Double(r), green: Double(g), blue: Double(b), alpha: 1)
        _ = tick
        v.setNeedsDisplay()
    }
}
