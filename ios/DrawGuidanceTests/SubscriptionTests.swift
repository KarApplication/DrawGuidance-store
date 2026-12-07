import XCTest
@testable import DrawGuidance

/// App Store aboneliğinin sunucuyla ortak parçaları.
final class SubscriptionTests: XCTestCase {
    /// Sunucudaki AppleStates.appAccountToken ile aynı test vektörü.
    func testAppAccountTokenMatchesServer() {
        XCTAssertEqual(AppAccountToken.forUid("test-uid-123"), UUID(uuidString: "a8c418aa-055f-8fdb-9801-967606c84f12"))
    }

    func testServerSubscriptionDecodesAndGrants() throws {
        let json = """
        {"planId":"premium","status":"ACTIVE","active":true,"productId":"drawguidance_premium",
         "expiryTime":"2099-01-01T00:00:00.123Z","autoRenewing":true,"features":["ads.none","comic.effects"],
         "store":"GOOGLE_PLAY","appAccountToken":"x","unknown":1}
        """
        let s = try JSONDecoder().decode(ServerSubscription.self, from: Data(json.utf8))
        XCTAssertTrue(s.grants(FeatureKeys.ADS_NONE))
        XCTAssertFalse(s.grants(FeatureKeys.MODEL3D_EXPORT))
        XCTAssertEqual(s.store, ServerSubscription.STORE_PLAY)
        // Önbellek gidiş-dönüşü
        let back = try JSONDecoder().decode(ServerSubscription.self, from: JSONEncoder().encode(s))
        XCTAssertTrue(back.grants(FeatureKeys.ADS_NONE))

        let expired = try JSONDecoder().decode(ServerSubscription.self, from: Data(
            #"{"active":true,"features":["ads.none"],"expiryTime":"2001-01-01T00:00:00Z"}"#.utf8))
        XCTAssertFalse(expired.grants(FeatureKeys.ADS_NONE))
        XCTAssertFalse(ServerSubscription().grants(FeatureKeys.ADS_NONE))
    }

    /// v58 App Store 3.1.2: gizlilik bağlantısı güncel siteye ve kullanıcının diline gider (eski alan adı kullanılmaz).
    func testPrivacyUrlUsesCurrentSiteAndLanguage() {
        XCTAssertEqual(SubscriptionView.privacyUrl(language: "tr-TR").absoluteString,
                       "https://drawguidance.karapplication.store/tr/privacy")
        XCTAssertEqual(SubscriptionView.privacyUrl(language: "zh-Hans-CN").absoluteString,
                       "https://drawguidance.karapplication.store/zh/privacy")
        XCTAssertEqual(SubscriptionView.privacyUrl(language: "ja").absoluteString,
                       "https://drawguidance.karapplication.store/ja/privacy")
        // Sitede olmayan diller (Kazakça, Hintçe) ve dil yoksa İngilizce
        XCTAssertEqual(SubscriptionView.privacyUrl(language: "kk-KZ").absoluteString,
                       "https://drawguidance.karapplication.store/en/privacy")
        XCTAssertEqual(SubscriptionView.privacyUrl(language: "hi").absoluteString,
                       "https://drawguidance.karapplication.store/en/privacy")
        XCTAssertEqual(SubscriptionView.privacyUrl(language: nil).absoluteString,
                       "https://drawguidance.karapplication.store/en/privacy")
        XCTAssertFalse(SubscriptionView.privacyUrl.absoluteString.contains("ahmetkar.com"))
    }

    /// v58 abonelik sayfasının yasal metinleri ve düğmeleri uygulamanın 9 dilinin hepsinde var.
    func testSubscriptionTextsExistInEveryLanguage() throws {
        let keys = ["ios.sub.legal", "ios.sub.terms", "ios.sub.privacy", "ios.sub.restore", "ios.sub.manage",
                    "ios.sub.manage_play", "ios.sub.from_play", "ios.sub.linked", "ios.sub.other_account",
                    "ios.sub.cross_platform", "ios.sub.store_unavailable"]
        for lang in ["tr", "en", "ar", "ja", "ko", "ru", "zh-Hans", "hi", "kk"] {
            let path = try XCTUnwrap(Bundle.main.path(forResource: "Localizable", ofType: "strings", inDirectory: nil,
                                                      forLocalization: lang), "Localizable.strings yok: \(lang)")
            let dict = try XCTUnwrap(NSDictionary(contentsOfFile: path) as? [String: String], "okunamadı: \(lang)")
            for k in keys {
                let v = try XCTUnwrap(dict[k], "\(lang): \(k) eksik")
                XCTAssertFalse(v.isEmpty, "\(lang): \(k) boş")
            }
            // Otomatik yenileme açıklamasında 24 saat kuralı geçmeli
            XCTAssertTrue(dict["ios.sub.legal"]!.contains("24"), "\(lang): yenileme açıklaması eksik")
        }
    }
}
