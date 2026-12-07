import Foundation

/// v59 K14e 2B kişisel fırçalar (Android `CanvasEditViewModel.personalBrushes`): bütün tuvallerde ortak, UserDefaults'ta.
@MainActor
final class PersonalBrushStore: ObservableObject {
    static let shared = PersonalBrushStore()
    private let key = "brush_quick.personal2d"
    private let defaults: UserDefaults

    @Published private(set) var brushes: [PersonalBrushes2D.Brush]

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        brushes = PersonalBrushes2D.decode(defaults.string(forKey: "brush_quick.personal2d"))
    }

    private func save(_ list: [PersonalBrushes2D.Brush]) {
        brushes = list
        defaults.set(PersonalBrushes2D.encode(list), forKey: key)
    }

    /// Fırçayı bütün ayarlarıyla kaydeder; kimliği döner.
    @discardableResult
    func add(_ name: String, fallback: String, settings s: BrushSettings) -> String {
        let b = PersonalBrushes2D.Brush(id: UUID().uuidString.lowercased(), name: PersonalBrushes2D.cleanName(name, fallback),
                                        base: s.brushType, size: s.sizePx, opacity: s.opacity, flow: s.flow, strength: s.strength,
                                        params: s.tuning.params(s.brushType))
        save(PersonalBrushes2D.add(brushes, b))
        return b.id
    }

    func remove(_ id: String) { save(PersonalBrushes2D.remove(brushes, id)) }

    func rename(_ id: String, _ name: String) { save(PersonalBrushes2D.rename(brushes, id, name)) }
}
