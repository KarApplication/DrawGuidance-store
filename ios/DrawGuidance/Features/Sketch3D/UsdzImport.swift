import Foundation
import ModelIO

/// v58 B7.1 USDZ içe aktarma (yalnız iOS): ModelIO dosyayı açar ve OBJ olarak yazar; OBJ sonra `ObjImport` ile GLB'ye
/// çevrilir (Android'de USDZ yok; OBJ ve GLB var). USDZ'nin dokuları ModelIO OBJ'ye yazabildiği ölçüde alınır.
enum UsdzImport {
    static func toGlb(_ bytes: [UInt8], name: String) throws -> [UInt8] {
        let fm = FileManager.default
        let dir = fm.temporaryDirectory.appendingPathComponent("usd-\(UUID().uuidString)")
        try fm.createDirectory(at: dir, withIntermediateDirectories: true)
        defer { try? fm.removeItem(at: dir) }
        let ext = (name as NSString).pathExtension.lowercased()
        let src = dir.appendingPathComponent("model.\(ext.isEmpty ? "usdz" : ext)")
        try Data(bytes).write(to: src)
        guard MDLAsset.canImportFileExtension(src.pathExtension), MDLAsset.canExportFileExtension("obj") else {
            throw ObjImport.ObjError(description: ObjImport.BAD)
        }
        let asset = MDLAsset(url: src)
        if asset.count == 0 { throw ObjImport.ObjError(description: ObjImport.NO_FACES) }
        let obj = dir.appendingPathComponent("model.obj")
        try asset.export(to: obj)
        let text = try String(contentsOf: obj, encoding: .utf8)
        var files: [String: [UInt8]] = [:]
        for f in (try? fm.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil)) ?? [] where f.lastPathComponent != obj.lastPathComponent && f.lastPathComponent != src.lastPathComponent {
            if let d = try? Data(contentsOf: f) { files[f.lastPathComponent] = [UInt8](d) }
        }
        return try ObjImport.toGlb(text, files: files)
    }
}
