import SwiftUI

/*
 * v56 K9 (Android `V56BottomPanel.kt`): simgeli ve yazılı alt panel düğmeleri, simgeli başlıklı gruplar ve birden çok
 * alt panelin üst üste binmeden sekme olarak durduğu alt panel yuvası (Dönüştür, Sıvılaştır, Nesne kategorileri).
 */

struct PanelAction: Identifiable {
    let id: String
    let icon: String
    let label: String
    var selected = false
    var enabled = true
    var danger = false
    let action: () -> Void
}

struct PanelGroup: Identifiable {
    let title: String
    let icon: String
    let actions: [PanelAction]
    var id: String { title }
}

struct BottomTab: Identifiable {
    let id: String
    let icon: String
    let title: String
    let onClose: (() -> Void)?
    let content: AnyView
}

/// Simge üstte, ad altta.
struct PanelTile: View {
    let a: PanelAction

    private var tint: Color {
        if !a.enabled { return .secondary.opacity(0.45) }
        if a.danger { return .red }
        return a.selected ? .accentColor : .primary.opacity(0.85)
    }

    var body: some View {
        Button(action: a.action) {
            VStack(spacing: 4) {
                Image(systemName: a.icon).font(.system(size: 19, weight: .medium)).frame(height: 22)
                Text(a.label).font(.caption2.weight(.medium)).lineLimit(2).multilineTextAlignment(.center).minimumScaleFactor(0.8)
            }
            .foregroundStyle(tint)
            .frame(width: 74, height: 62)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(a.selected ? Color.accentColor.opacity(0.14) : Color(uiColor: .secondarySystemGroupedBackground)))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(a.selected ? Color.accentColor : Color.secondary.opacity(0.22), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .disabled(!a.enabled)
        .accessibilityLabel(a.label)
        .accessibilityAddTraits(a.selected ? .isSelected : [])
        .accessibilityIdentifier(a.id)
    }
}

/// Gruplar. v56 K10 madde 2: birden çok grup varsa üstte simgeli grup sekmeleri, altında yalnız seçili grubun düğmeleri
/// tek satırda (yana kayar); panel alçak kalır, tuvali kapatmaz. Tek grupta yalnız başlık ve düğme satırı.
struct PanelGroupsView: View {
    let groups: [PanelGroup]
    @State private var selected = 0

    var body: some View {
        let shown = groups.filter { !$0.actions.isEmpty }
        if !shown.isEmpty {
            let current = shown[min(max(selected, 0), shown.count - 1)]
            VStack(alignment: .leading, spacing: 6) {
                if shown.count > 1 {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(Array(shown.enumerated()), id: \.element.id) { i, g in
                                let on = g.id == current.id
                                Button { selected = i } label: {
                                    Label(g.title, systemImage: g.icon).font(.footnote.weight(.semibold)).lineLimit(1)
                                        .foregroundStyle(on ? Color.accentColor : Color.secondary)
                                        .padding(.horizontal, 10).padding(.vertical, 5)
                                        .background(Capsule().fill(on ? Color.accentColor.opacity(0.14) : Color.clear))
                                        .overlay(Capsule().stroke(on ? Color.accentColor : Color.secondary.opacity(0.3), lineWidth: 1))
                                }
                                .buttonStyle(.plain)
                                .accessibilityAddTraits(on ? .isSelected : [])
                                .accessibilityIdentifier("v56_grp_tab_\(i)")
                            }
                        }
                    }
                } else {
                    Label(current.title, systemImage: current.icon).font(.footnote.weight(.semibold)).foregroundStyle(Color.accentColor)
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) { ForEach(current.actions) { PanelTile(a: $0) } }
                }
            }
            .onChangeCompat(of: shown.map(\.id)) { old, new in if old.count != new.count { selected = 0 } }
        }
    }
}

/// v56 K10: alt panel yuvasının ekrandaki yüksekliği; uyarı kutuları ve seçim menüsü bunun üstünde durur.
@MainActor
final class V56PanelMetrics: ObservableObject {
    static let shared = V56PanelMetrics()
    @Published var bottomHeight: CGFloat = 0
}

/// Alt satır (Sıfırla, İptal, Bitti): simgeli hap düğmeler.
struct PanelFooterView: View {
    let actions: [PanelAction]

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                Spacer(minLength: 0)
                ForEach(actions) { a in
                    Button(action: a.action) {
                        Label(a.label, systemImage: a.icon).font(.footnote.weight(.semibold)).lineLimit(1)
                            .foregroundStyle(a.selected ? Color.white : (a.danger ? Color.red : Color.primary))
                            .padding(.horizontal, 14).padding(.vertical, 8)
                            .background(Capsule().fill(a.selected ? Color.accentColor : Color(uiColor: .secondarySystemGroupedBackground)))
                            .overlay(Capsule().stroke(a.selected ? Color.accentColor : Color.secondary.opacity(0.22), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .disabled(!a.enabled)
                    .accessibilityIdentifier(a.id)
                }
            }
        }
    }
}

/// Alt panel yuvası: açık alt paneller tek kartta sekme olarak durur; yeni açılan öne gelir.
/// v56 K10: kart tutamaçtan sürüklenip taşınır (çift dokunuş yerine döndürür), küçültülebilir; içerik ekranın en fazla
/// ~%32'si kadar uzar (tuvalin altında kalır); her sekmenin köşesinde kapatma düğmesi. Kartın dışı dokunuşları geçirir
/// (panel açıkken tuval kaydırılır). Yüksekliği [V56PanelMetrics] ile bildirilir.
struct V56BottomPanelHost: View {
    let tabs: [BottomTab]
    @State private var selected: String?
    @State private var known: [String] = []
    @State private var drag: CGSize = .zero
    @State private var dragStart: CGSize?
    @State private var collapsed = false
    @ObservedObject private var metrics = V56PanelMetrics.shared

    var body: some View {
        Group {
            if !tabs.isEmpty {
                let current = tabs.first { $0.id == selected } ?? tabs.last!
                GeometryReader { geo in
                    VStack(spacing: 0) {
                        Spacer(minLength: 0).allowsHitTesting(false)
                        card(current, geo.size)
                            .offset(drag)
                            .background(GeometryReader { g in
                                Color.clear.preference(key: PanelHeightKey.self, value: drag.height < 0 ? 0 : g.size.height + 8)
                            })
                    }
                    .frame(maxWidth: .infinity)
                }
                .onAppear { sync() }
                .onChangeCompat(of: tabs.map(\.id)) { _, _ in sync() }
                .onPreferenceChange(PanelHeightKey.self) { h in if metrics.bottomHeight != h { metrics.bottomHeight = h } }
                .onDisappear { metrics.bottomHeight = 0 }
            }
        }
    }

    private func card(_ current: BottomTab, _ area: CGSize) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                // Tutamaç: sürükle-taşı, çift dokunuş yerine döndürür
                Image(systemName: "line.3.horizontal").font(.system(size: 15, weight: .semibold)).foregroundStyle(.secondary)
                    .frame(width: 28, height: 34).contentShape(Rectangle())
                    .gesture(DragGesture(minimumDistance: 2).onChanged { v in
                        let start = dragStart ?? drag
                        if dragStart == nil { dragStart = drag }
                        let maxX = area.width * 0.5, maxY = area.height * 0.75
                        drag = CGSize(width: min(max(start.width + v.translation.width, -maxX), maxX),
                                      height: min(max(start.height + v.translation.height, -maxY), 0))
                    }.onEnded { _ in dragStart = nil })
                    .onTapGesture(count: 2) { withAnimation(.easeOut(duration: 0.2)) { drag = .zero } }
                    .accessibilityLabel(L("mode_move"))
                    .accessibilityIdentifier("v56_panel_drag")
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(tabs) { t in
                            let on = t.id == current.id
                            Button { selected = t.id; collapsed = false } label: {
                                Label(t.title, systemImage: t.icon).font(.footnote.weight(.semibold)).lineLimit(1)
                                    .foregroundStyle(on ? Color.white : Color.primary)
                                    .padding(.horizontal, 12).padding(.vertical, 6)
                                    .background(Capsule().fill(on ? Color.accentColor : Color(uiColor: .secondarySystemGroupedBackground)))
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(on ? .isSelected : [])
                            .accessibilityIdentifier("v56_tab_\(t.id)")
                        }
                    }
                }
                Button { withAnimation(.easeOut(duration: 0.2)) { collapsed.toggle() } } label: {
                    Image(systemName: collapsed ? "chevron.up" : "chevron.down").font(.system(size: 13, weight: .semibold)).foregroundStyle(.secondary)
                        .frame(width: 30, height: 32)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("v56_tab_collapse")
                if let close = current.onClose {
                    Button(action: close) {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(.secondary)
                            .frame(width: 30, height: 32)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L("close"))
                    .accessibilityIdentifier("v56_tab_close")
                }
            }
            if !collapsed {
                ScrollView { current.content.frame(maxWidth: .infinity, alignment: .leading) }
                    .frame(maxHeight: area.height * 0.32)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(.horizontal, 10).padding(.vertical, 8)
        .frame(maxWidth: 720)
        .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color(uiColor: .systemBackground).opacity(0.97)))
        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(Color.secondary.opacity(0.2), lineWidth: 1))
        .shadow(color: .black.opacity(0.12), radius: 10, y: 3)
        .padding(.horizontal, 8).padding(.bottom, 8)
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("v56_bottom_panel")
    }

    private func sync() {
        let ids = tabs.map(\.id)
        if let fresh = ids.last(where: { !known.contains($0) }) { selected = fresh; collapsed = false }
        if let s = selected, !ids.contains(s) { selected = ids.last }
        known = ids
    }
}

/// v56 K10 madde 2.1: alttaki çubuk ve uyarılar alt panel kartının üstüne çıkar (üst üste binmez).
private struct AbovePanelModifier: ViewModifier {
    @ObservedObject var metrics = V56PanelMetrics.shared
    func body(content: Content) -> some View { content.padding(.bottom, metrics.bottomHeight) }
}

extension View {
    func v56AbovePanel() -> some View { modifier(AbovePanelModifier()) }
}

private struct PanelHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

/// v56 K9 alt panel sekmeleri: Nesne (kategori seçici), açılan Nesne kategorileri, Dönüştür ve Sıvılaştır.
struct V56PanelTabsHost: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @ObservedObject var transform: TransformController
    @ObservedObject var liquify: LiquifyController
    @ObservedObject var vectorTools: VectorToolsController

    var body: some View {
        V56BottomPanelHost(tabs: tabs)
            .onChangeCompat(of: store.selectedIds.isEmpty) { _, empty in if empty { vm.closeObjectPanels() } }
            .onChangeCompat(of: vm.mode) { _, m in if m != .SELECT && m != .EDIT_PICK { vm.closeObjectPanels() } }
            // v64 Canlandır sekmesi: şekil seçiliyken ve Seç/Düzenle'de açık kalır, başka yere geçince kapanır
            .onChangeCompat(of: store.selectedIds) { _, ids in if let id = vm.animPanel, !ids.contains(id) { vm.shapes.paramShapes.closePanel() } }
            .onChangeCompat(of: vm.mode) { _, m in if vm.animPanel != nil && m != .SELECT && m != .EDIT_PICK { vm.shapes.paramShapes.closePanel() } }
            .onDisappear { vm.shapes.paramShapes.closePanel() }
    }

    private var tabs: [BottomTab] {
        var t: [BottomTab] = []
        // v64 eğitimde seçim paneli açılmaz: gösterimin çizildiği yeri kapatmasın
        if vm.tutorial.active { return t }
        // v59 K24 Seç menüsü (çocuk modu dışında) taşınabilir, sekmeli alt panelde
        if vm.mode == .SELECT && !store.selectedIds.isEmpty && store.canvas?.kind != .KIDS {
            t.append(BottomTab(id: "select", icon: "cursorarrow.rays", title: L("mode_select"), onClose: { vm.selection.clear() },
                               content: AnyView(V59SelectPanel(vm: vm, store: store))))
        }
        if vm.objectMenuOpen {
            t.append(BottomTab(id: "object", icon: "square.on.circle", title: L("v56_object_menu"), onClose: { vm.closeObjectPanels() },
                               content: AnyView(V56ObjectChooser(vm: vm))))
        }
        for c in vm.objectTabs {
            t.append(BottomTab(id: "obj_\(c.rawValue)", icon: c.icon, title: L(c.titleKey), onClose: { vm.objectTabs.removeAll { $0 == c } },
                               content: AnyView(V56ObjectCategoryPanel(vm: vm, cat: c) { vm.objectTabs.removeAll { $0 == c } })))
        }
        if transform.state != nil {
            t.append(BottomTab(id: "transform", icon: "skew", title: L("v56_transform"), onClose: { transform.cancel() },
                               content: AnyView(V56TransformPanelContent(transform: transform, advanced: vm.v56(.ADV_TRANSFORM)))))
        }
        // v56 K10 madde 2.1: sihirli değnek ayarları da alt panel sekmesi (uyarılarla çakışmaz)
        if vm.mode == .SELECT && vm.canvasPick == .MAGIC_WAND {
            t.append(BottomTab(id: "wand", icon: "wand.and.stars", title: L("v56_magic_wand"), onClose: { vm.toggleCanvasPick(.MAGIC_WAND) },
                               content: AnyView(V56WandPanel(vm: vm))))
        }
        if vectorTools.panel {
            // v64 K4b sekme adı açılan menünün grubu
            let groupTitle: String
            switch vectorTools.group {
            case .RESHAPE: groupTitle = "v64_vt_grp_reshape"
            case .DRAW: groupTitle = "v64_vt_grp_draw"
            case .SELECT: groupTitle = "v64_vt_grp_select"
            case .PATH: groupTitle = "v64_vt_grp_path"
            }
            t.append(BottomTab(id: "vector_tools", icon: "scribble.variable", title: L(groupTitle), onClose: { vectorTools.closePanel() },
                               content: AnyView(V64VectorToolsPanel(vm: vm, vt: vectorTools))))
        }
        if let id = vm.animPanel {
            t.append(BottomTab(id: "anim", icon: "play.circle", title: L("v64_anim_open"), onClose: { vm.shapes.paramShapes.closePanel() },
                               content: AnyView(ParamAnimPanel(params: vm.shapes.paramShapes, store: store, strokeId: id))))
        }
        if liquify.target != nil {
            t.append(BottomTab(id: "liquify", icon: "water.waves", title: L("v56_liquify"), onClose: { liquify.cancel() },
                               content: AnyView(V56LiquifyContent(liquify: liquify))))
        }
        return t
    }
}
