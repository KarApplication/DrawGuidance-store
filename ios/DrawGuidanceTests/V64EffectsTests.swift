import XCTest
@testable import DrawGuidance

/// v64 K5–K7 (Android `V64EffectsTest`): 194 efekt (12 kategoride 195 görünüm), her biri boyutu korur, deterministik
/// ve Android ile aynı sonucu verir (her kanalın ortalaması Android'in ürettiği değere ±3 yakın).
final class V64EffectsTests: XCTestCase {
    private func sample(_ w: Int = 48, _ h: Int = 40) -> FxImage {
        FxImage(w, h, (0..<(w * h)).map { i in
            let x = i % w, y = i / w, dx = x - w / 2, dy = y - h / 2
            if x < 4 && y < 4 { return 0 }
            if dx * dx + dy * dy < 90 { return Fx.argb(255, 230, 60, 40) }
            if (x + y) % 11 == 0 { return Fx.argb(255, 20, 20, 30) }
            return Fx.argb(255, x * 255 / w, y * 255 / h, 160)
        })
    }

    /// Android'in aynı deneme resminde ürettiği kanal ortalamaları (a, r, g, b).
    static let golden: [String: [Double]] = [
        "brightness": [252.88, 174.81, 153.11, 182.17],
        "contrast": [252.88, 133.92, 98.97, 136.84],
        "auto_contrast": [252.88, 135.56, 104.43, 134.92],
        "exposure": [252.88, 170.46, 146.95, 209.33],
        "gamma": [252.88, 149.9, 127.84, 154.87],
        "levels": [252.88, 133.23, 102.75, 132.07],
        "curves": [252.88, 132.16, 104.71, 134.05],
        "color_balance": [252.88, 139.4, 106.12, 126.03],
        "hue": [252.88, 138.68, 111.51, 125.69],
        "saturation": [252.88, 134.0, 101.67, 131.87],
        "vibrance": [252.88, 132.11, 104.38, 132.19],
        "temperature": [252.88, 144.61, 108.12, 119.27],
        "tint": [252.88, 135.78, 98.39, 135.17],
        "invert": [252.88, 123.22, 148.88, 123.83],
        "grayscale": [252.88, 116.71, 116.71, 116.71],
        "desaturate": [252.88, 112.84, 112.84, 112.84],
        "threshold": [252.88, 97.35, 97.35, 97.35],
        "posterize": [252.88, 132.51, 103.3, 156.33],
        "colorize": [252.88, 157.52, 116.71, 75.81],
        "gradient_map": [252.88, 185.45, 78.54, 112.53],
        "lut": [252.88, 132.68, 133.14, 135.05],
        "selective_color": [252.88, 137.09, 106.12, 127.61],
        "channel_mixer": [252.88, 131.78, 106.12, 123.7],
        "color_transfer": [252.88, 183.84, 116.79, 98.5],
        "color_to_alpha": [250.07, 131.78, 106.12, 131.17],
        "sharpen": [252.88, 136.91, 112.84, 144.06],
        "unsharp_mask": [252.88, 137.93, 112.91, 140.15],
        "high_pass": [252.88, 131.29, 130.98, 129.6],
        "clarity": [252.88, 133.38, 107.53, 132.12],
        "texture_enhance": [252.88, 136.11, 110.54, 136.23],
        "detail_enhance": [252.88, 135.34, 109.71, 135.33],
        "edge_enhance": [252.88, 142.22, 120.5, 157.92],
        "local_contrast": [252.88, 133.97, 108.32, 133.49],
        "high_frequency": [252.88, 137.09, 111.76, 138.16],
        "mean_removal": [252.88, 143.42, 122.23, 157.92],
        "add_noise": [252.88, 132.37, 106.39, 131.29],
        "gaussian_noise": [252.88, 132.14, 105.9, 131.97],
        "uniform_noise": [252.88, 131.68, 106.64, 131.79],
        "salt_pepper": [252.88, 132.13, 107.05, 131.44],
        "film_grain": [252.88, 131.75, 106.08, 131.09],
        "paper_texture": [252.88, 122.68, 98.81, 122.08],
        "canvas_texture": [252.88, 124.63, 100.36, 123.87],
        "watercolor_paper": [252.88, 117.84, 94.95, 117.24],
        "noise_reduction": [252.88, 132.44, 106.39, 132.0],
        "gaussian_nr": [252.85, 130.23, 104.65, 129.88],
        "median_denoise": [252.88, 139.07, 112.68, 140.31],
        "wavelet_denoise": [252.88, 129.34, 103.69, 128.53],
        "dust_scratches": [252.88, 139.09, 113.21, 139.87],
        "box_blur": [252.85, 130.99, 105.38, 130.43],
        "gaussian_blur": [252.61, 129.31, 103.77, 128.7],
        "motion_blur": [252.32, 132.0, 106.21, 131.08],
        "radial_blur": [253.1, 131.78, 106.12, 131.32],
        "zoom_blur": [254.07, 134.93, 104.84, 128.98],
        "lens_blur": [252.84, 131.81, 106.11, 131.2],
        "bokeh_blur": [252.79, 135.08, 114.24, 136.82],
        "surface_blur": [252.88, 131.81, 106.16, 131.38],
        "bilateral_blur": [252.88, 132.17, 106.21, 131.83],
        "median_blur": [252.88, 138.6, 112.25, 140.73],
        "directional_blur": [254.64, 168.48, 64.22, 134.07],
        "angular_blur": [253.48, 131.76, 106.08, 131.45],
        "tilt_shift": [252.29, 132.81, 103.13, 127.07],
        "depth_of_field": [252.01, 132.82, 102.91, 127.02],
        "smart_blur": [252.88, 131.8, 106.14, 131.35],
        "oil_painting": [252.88, 140.87, 112.16, 138.68],
        "watercolor": [252.85, 145.15, 120.94, 148.14],
        "gouache": [252.88, 142.32, 108.48, 136.5],
        "acrylic": [252.88, 142.35, 108.48, 140.56],
        "pastel": [252.8, 152.56, 135.31, 152.58],
        "colored_pencil": [252.88, 219.64, 218.46, 219.28],
        "pencil_sketch": [252.88, 234.75, 234.75, 234.75],
        "charcoal": [252.88, 225.64, 225.64, 225.64],
        "ink_drawing": [252.88, 255.0, 255.0, 255.0],
        "pen_ink": [252.88, 207.71, 207.71, 207.71],
        "comic_book": [252.85, 130.2, 105.94, 145.78],
        "manga": [252.88, 128.83, 128.83, 128.83],
        "halftone": [252.88, 193.3, 173.2, 199.08],
        "crosshatching": [252.88, 147.7, 147.7, 147.7],
        "stippling": [252.88, 53.32, 53.32, 53.32],
        "pointillism": [252.88, 128.42, 103.78, 125.57],
        "line_art": [252.88, 251.28, 251.28, 251.28],
        "cartoon": [252.88, 132.87, 104.1, 130.77],
        "cel_shading": [252.85, 140.22, 114.38, 149.88],
        "pop_art": [252.88, 216.98, 115.82, 112.11],
        "vintage_poster": [252.88, 144.22, 106.69, 115.32],
        "woodcut": [252.88, 119.26, 119.26, 119.26],
        "linocut": [252.88, 144.82, 144.82, 144.82],
        "engraving": [252.88, 136.02, 136.02, 136.02],
        "etching": [252.88, 167.59, 158.84, 144.44],
        "lithography": [252.88, 119.02, 119.02, 119.02],
        "pixel_art": [252.86, 130.24, 110.21, 130.04],
        "edge_detection": [252.88, 59.56, 59.56, 59.56],
        "sobel_edge": [252.88, 23.14, 23.14, 23.14],
        "canny_edge": [252.88, 0.0, 0.0, 0.0],
        "laplacian_edge": [252.85, 21.86, 21.86, 21.86],
        "prewitt_edge": [252.88, 21.4, 21.4, 21.4],
        "contour_detection": [252.88, 230.03, 230.03, 230.03],
        "outline": [254.87, 131.92, 106.25, 131.3],
        "find_edges": [252.88, 211.76, 211.98, 214.47],
        "edge_glow": [252.88, 21.6, 22.35, 23.52],
        "line_extraction": [252.88, 246.37, 246.37, 246.37],
        "sketch_edges": [252.88, 239.79, 239.79, 239.79],
        "emboss": [252.88, 109.6, 109.6, 109.6],
        "relief": [252.88, 119.97, 92.74, 118.19],
        "bevel": [252.88, 118.42, 97.99, 119.54],
        "drop_shadow": [252.88, 131.78, 106.12, 131.17],
        "inner_shadow": [252.88, 131.21, 105.43, 128.04],
        "outer_glow": [254.04, 133.91, 107.96, 131.6],
        "inner_glow": [252.88, 135.08, 109.0, 131.79],
        "bloom": [252.88, 138.06, 113.12, 139.36],
        "gaussian_glow": [252.88, 153.23, 128.26, 161.05],
        "light_rays": [252.88, 174.17, 175.57, 175.3],
        "god_rays": [252.88, 141.46, 113.99, 144.09],
        "lens_flare": [252.88, 134.83, 111.69, 134.42],
        "vignette": [252.88, 101.93, 77.16, 93.86],
        "ambient_light": [252.88, 140.72, 111.44, 124.13],
        "rim_light": [252.88, 134.33, 108.61, 132.29],
        "highlight": [252.88, 123.38, 101.24, 129.63],
        "shadow_enhance": [252.88, 139.55, 115.41, 135.56],
        "dodge": [252.88, 143.96, 117.81, 154.83],
        "burn": [252.88, 120.63, 91.81, 114.29],
        "soft_light": [252.88, 147.28, 108.75, 114.34],
        "hard_light": [252.88, 96.91, 129.27, 176.77],
        "wave": [253.7, 131.41, 113.6, 131.31],
        "ripple": [250.49, 119.58, 114.6, 144.38],
        "twirl": [252.88, 131.69, 106.2, 131.31],
        "swirl": [252.88, 131.89, 106.3, 131.42],
        "pinch": [252.88, 124.54, 109.71, 137.99],
        "bulge": [252.88, 140.85, 101.31, 122.18],
        "spherize": [252.88, 142.52, 100.63, 120.83],
        "distort": [254.4, 138.47, 108.14, 128.11],
        "displacement_map": [247.66, 127.27, 102.72, 128.93],
        "perspective": [246.27, 132.8, 95.89, 127.24],
        "lens_distortion": [249.95, 131.35, 106.4, 130.27],
        "fisheye": [252.88, 143.17, 100.25, 120.13],
        "polar": [255.0, 127.78, 170.31, 136.39],
        "kaleidoscope": [255.0, 204.06, 133.03, 131.39],
        "mirror": [250.75, 75.36, 106.45, 130.96],
        "tile": [251.81, 126.77, 106.46, 131.22],
        "seamless_tile": [254.79, 144.95, 99.51, 119.69],
        "offset": [252.88, 131.78, 106.12, 131.17],
        "shear": [255.0, 132.72, 106.17, 132.46],
        "bump_map": [252.88, 123.19, 99.25, 123.52],
        "normal_map": [252.88, 124.79, 133.79, 254.32],
        "height_map": [252.88, 115.19, 115.19, 115.19],
        "phong_bump": [252.88, 147.06, 125.03, 152.2],
        "metallic": [252.88, 145.43, 145.43, 152.18],
        "chrome": [252.88, 114.12, 114.12, 125.28],
        "glass": [254.67, 143.27, 124.86, 150.38],
        "plastic": [252.88, 165.54, 142.36, 172.23],
        "bevel_emboss": [252.88, 118.0, 97.59, 119.55],
        "surface_relief": [252.88, 123.13, 96.64, 121.56],
        "pixelize": [252.87, 131.37, 105.7, 130.47],
        "mosaic": [252.24, 118.61, 95.54, 117.76],
        "crystallize": [252.86, 131.45, 105.51, 130.81],
        "pointillize": [253.3, 175.39, 161.86, 179.22],
        "color_quantization": [252.88, 125.73, 108.53, 134.87],
        "palettize": [252.88, 131.4, 107.96, 120.25],
        "index_color": [252.88, 131.86, 106.12, 130.9],
        "dithering": [252.88, 132.81, 106.52, 132.02],
        "ordered_dithering": [252.88, 128.3, 109.04, 132.15],
        "floyd_steinberg": [252.88, 133.21, 107.58, 132.28],
        "bayer_dithering": [252.88, 130.55, 106.78, 130.95],
        "color_reduction": [252.88, 132.33, 103.05, 143.75],
        "palette_extraction": [252.88, 132.6, 111.17, 135.07],
        "erosion": [252.88, 145.96, 128.36, 145.17],
        "dilation": [252.88, 63.39, 41.88, 55.51],
        "opening": [252.88, 139.71, 114.15, 140.67],
        "closing": [252.88, 123.47, 97.17, 124.82],
        "skeletonization": [255.0, 222.86, 222.86, 222.86],
        "morph_gradient": [252.88, 48.47, 48.47, 48.47],
        "distance_transform": [255.0, 2.53, 2.53, 2.53],
        "contour_extraction": [255.0, 227.24, 227.24, 227.24],
        "shape_smoothing": [255.0, 105.98, 105.98, 105.98],
        "corner_rounding": [252.88, 139.89, 113.73, 141.13],
        "auto_color": [252.88, 135.0, 109.19, 199.0],
        "auto_white_balance": [252.88, 123.09, 120.92, 123.04],
        "color_replacement": [252.88, 101.29, 103.16, 163.61],
        "selective_blur": [252.88, 131.79, 106.13, 131.35],
        "background_blur": [252.88, 135.5, 102.55, 124.49],
        "background_removal": [155.54, 131.78, 106.12, 131.17],
        "foreground_extraction": [197.26, 131.78, 106.12, 131.17],
        "alpha_mask": [116.71, 131.78, 106.12, 131.17],
        "transparency": [151.73, 131.78, 106.12, 131.17],
        "channel_isolation": [252.88, 131.78, 0.0, 0.0],
        "channel_maximize": [252.88, 87.75, 51.49, 46.15],
        "channel_minimize": [252.88, 171.0, 170.41, 210.22],
        "normalize": [252.88, 131.22, 101.1, 129.39],
        "wavelet_decompose": [252.88, 128.75, 128.68, 128.51],
        "frequency_separation": [252.61, 129.31, 103.77, 128.7],
        "texture_synthesis": [253.94, 100.93, 75.54, 127.19],
        "pattern_generation": [252.88, 112.85, 88.43, 110.33],
        "fractal_generation": [252.88, 74.04, 84.18, 167.01],
        "raindrops": [252.88, 109.14, 105.71, 138.05],
        "small_tiles": [251.83, 163.27, 145.99, 164.08]
    ]

    func testCatalog() {
        XCTAssertEqual(V64Effects.all.count, 194)
        XCTAssertEqual((1...12).map { V64Effects.of($0).count }, [25, 15, 10, 13, 27, 14, 19, 18, 11, 13, 10, 20])
        XCTAssertEqual(Set(V64Effects.all.map(\.id)).count, 194)
    }

    func testMatchesAndroid() {
        let src = sample()
        var far: [String] = []
        for d in V64Effects.all {
            let out = V64Effects.apply(d.id, src)
            XCTAssertEqual(out.w, src.w, d.id); XCTAssertEqual(out.h, src.h, d.id)
            XCTAssertEqual(out.px, V64Effects.apply(d.id, src).px, "deterministik \(d.id)")
            var m = [Double](repeating: 0, count: 4)
            for c in out.px { m[0] += Double(Fx.a(c)); m[1] += Double(Fx.r(c)); m[2] += Double(Fx.g(c)); m[3] += Double(Fx.b(c)) }
            m = m.map { $0 / Double(out.px.count) }
            guard let gld = Self.golden[d.id] else { XCTFail("altın değer yok: \(d.id)"); continue }
            for k in 0..<4 where abs(m[k] - gld[k]) > 3 { far.append("\(d.id)[\(k)] \(m[k]) ≠ \(gld[k])") }
        }
        XCTAssertTrue(far.isEmpty, far.joined(separator: "; "))
    }

    func testExact() {
        let src = sample()
        XCTAssertEqual(V64Effects.apply("invert", V64Effects.apply("invert", src)).px, src.px)
        for c in V64Effects.apply("grayscale", src).px { XCTAssertEqual(Fx.r(c), Fx.g(c)); XCTAssertEqual(Fx.g(c), Fx.b(c)) }
        XCTAssertEqual(V64Effects.apply("offset", V64Effects.apply("offset", src)).px, src.px)
        XCTAssertEqual(Fx.a(V64Effects.apply("brightness", src).px[0]), 0)
    }
}
