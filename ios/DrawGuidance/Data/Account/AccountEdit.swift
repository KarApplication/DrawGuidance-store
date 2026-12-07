import Foundation

/// v59 C15 hesap ayarları formu (Android `AccountForm`).
struct AccountForm: Equatable {
    var given = ""
    var family = ""
    var day = ""
    var month = ""
    var year = ""
    var email = ""
    var newPassword = ""
    var confirmPassword = ""
    var currentPassword = ""
}

/// v59 C15 formun kaydedilecek değişiklikleri ve doğrulanması (Android `AccountEdit` ile aynı kurallar).
enum AccountEdit {
    static let MIN_PASSWORD = 8

    enum Failure: Equatable {
        case birthInvalid, emailInvalid, passwordShort, passwordMismatch, currentPasswordRequired

        var messageKey: String {
            switch self {
            case .birthInvalid: return "birth_date_invalid"
            case .emailInvalid: return "v57_email_invalid"
            case .passwordShort: return "v57_password_rule"
            case .passwordMismatch: return "v57_password_mismatch"
            case .currentPasswordRequired: return "v59_account_current_password_required"
            }
        }
    }

    struct Plan: Equatable {
        let profile: Bool
        let birth: Date?
        let email: String?
        let password: String?
        var empty: Bool { !profile && email == nil && password == nil }
        var needsReauth: Bool { email != nil || password != nil }
    }

    private static var cal: Calendar { var c = Calendar(identifier: .gregorian); c.timeZone = TimeZone(identifier: "UTC")!; return c }

    static func initial(given: String?, family: String?, birthDate: String?, email: String?) -> AccountForm {
        var f = AccountForm(given: given ?? "", family: family ?? "", email: email ?? "")
        let parts = (birthDate ?? "").prefix(10).split(separator: "-").compactMap { Int($0) }
        if parts.count == 3 { f.year = String(parts[0]); f.month = String(parts[1]); f.day = String(parts[2]) }
        return f
    }

    static func parseBirth(_ day: String, _ month: String, _ year: String, today: Date = Date()) -> Date? {
        guard let d = Int(day.trimmingCharacters(in: .whitespaces)), let m = Int(month.trimmingCharacters(in: .whitespaces)),
              let y = Int(year.trimmingCharacters(in: .whitespaces)), y >= 1900 else { return nil }
        var c = DateComponents(); c.year = y; c.month = m; c.day = d
        guard let date = cal.date(from: c), cal.component(.day, from: date) == d, cal.component(.month, from: date) == m else { return nil }
        return date > today ? nil : date
    }

    static func isValidEmail(_ s: String) -> Bool {
        s.trimmingCharacters(in: .whitespaces).range(of: #"^[^@\s]+@[^@\s]+\.[^@\s]{2,}$"#, options: .regularExpression) != nil
    }

    /// Kaydedilmemiş değişiklik var mı (mevcut şifre tek başına değişiklik sayılmaz).
    static func dirty(_ original: AccountForm, _ form: AccountForm) -> Bool {
        var a = original, b = form
        a.currentPassword = ""; b.currentPassword = ""
        return a != b
    }

    static func plan(original: AccountForm, form: AccountForm, passwordUser: Bool, today: Date = Date()) -> (Plan?, Failure?) {
        func t(_ s: String) -> String { s.trimmingCharacters(in: .whitespaces) }
        let birthChanged = t(form.day) != t(original.day) || t(form.month) != t(original.month) || t(form.year) != t(original.year)
        let birth = parseBirth(form.day, form.month, form.year, today: today)
        if birthChanged && birth == nil { return (nil, .birthInvalid) }
        let profile = t(form.given) != t(original.given) || t(form.family) != t(original.family) || birthChanged
        var email: String?, password: String?
        if passwordUser {
            if t(form.email).lowercased() != t(original.email).lowercased() {
                if !isValidEmail(form.email) { return (nil, .emailInvalid) }
                email = t(form.email)
            }
            if !form.newPassword.isEmpty || !form.confirmPassword.isEmpty {
                if form.newPassword.count < MIN_PASSWORD { return (nil, .passwordShort) }
                if form.newPassword != form.confirmPassword { return (nil, .passwordMismatch) }
                password = form.newPassword
            }
            if (email != nil || password != nil) && form.currentPassword.isEmpty { return (nil, .currentPasswordRequired) }
        }
        return (Plan(profile: profile, birth: birthChanged ? birth : nil, email: email, password: password), nil)
    }
}
