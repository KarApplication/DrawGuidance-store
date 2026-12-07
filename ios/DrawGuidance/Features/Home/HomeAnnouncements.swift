import SwiftUI

/// v58 A2 Ana sayfadaki duyurular (Android `HomeAnnouncements`): sunucudan gelen (verisi ve küçük resmi inmiş) duyurular
/// en üstte kart olarak; ilk gösterildiğinde "gösterildi" işaretlenir, kapatılınca bir daha gösterilmez.
struct HomeAnnouncements: View {
    @ObservedObject var inbox: InboxRepository

    var body: some View {
        let list = inbox.announcements
        if !list.isEmpty {
            VStack(spacing: 12) {
                ForEach(list) { a in
                    AnnouncementCard(event: a) { inbox.dismiss(a.deliveryId) }
                        .onAppear { inbox.announcementShown(a.deliveryId) }
                }
            }
            .accessibilityIdentifier("home_announcements")
        }
    }
}

private struct AnnouncementCard: View {
    let event: InboxEvent
    let onClose: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Group {
                if let path = event.localPath, let img = UIImage(contentsOfFile: path) {
                    Image(uiImage: img).resizable().scaledToFill()
                } else {
                    Image(systemName: "megaphone.fill").font(.system(size: 30)).foregroundStyle(Color.accentColor)
                }
            }
            .frame(width: 72, height: 72)
            .background(Color.accentColor.opacity(0.08))
            .clipShape(RoundedRectangle(cornerRadius: 14))
            VStack(alignment: .leading, spacing: 4) {
                Text(event.title ?? "").font(.headline).lineLimit(2)
                Text(event.body ?? "").font(.subheadline).foregroundStyle(.secondary).lineLimit(6)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onClose) {
                Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(.secondary).frame(width: 32, height: 32)
            }
            .accessibilityLabel(L("v43_announcement_close"))
            .accessibilityIdentifier("announcement_close_\(event.refId)")
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 18).fill(Color(uiColor: .secondarySystemBackground)))
        .accessibilityIdentifier("announcement_\(event.refId)")
    }
}
