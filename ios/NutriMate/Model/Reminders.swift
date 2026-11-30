import Foundation
import UserNotifications
import BackgroundTasks

/// Локальные уведомления без сервера: расчёт — в SmartNotify, здесь только планирование в iOS,
/// кнопки «Готовить / Позже / Не сегодня / В список» и фоновое обновление.
enum Reminders {
    static let refreshTask = "kz.innotech.nutrimate.refresh"
    private static let prefix = "nutrimate."
    private static let dishCategory = "nutrimate.dish"
    private static let shopCategory = "nutrimate.shop"
    private static let plainCategory = "nutrimate.plain"

    static func requestPermission(_ done: @escaping (Bool) -> Void) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async { done(granted) }
        }
    }

    static func clear() {
        let center = UNUserNotificationCenter.current()
        center.getPendingNotificationRequests { reqs in
            let ids = reqs.map(\.identifier).filter { $0.hasPrefix(prefix) }
            center.removePendingNotificationRequests(withIdentifiers: ids)
        }
    }

    /// Кнопки в уведомлениях (на языке приложения — поэтому регистрируются при каждом планировании).
    static func registerCategories() {
        let cook = UNNotificationAction(identifier: "cook", title: L("Cook"), options: [.foreground])
        let toList = UNNotificationAction(identifier: "toList", title: L("To the list"), options: [])
        let later = UNNotificationAction(identifier: "later", title: L("In an hour"), options: [])
        let skip = UNNotificationAction(identifier: "skip", title: L("Not today"), options: [])
        UNUserNotificationCenter.current().setNotificationCategories([
            UNNotificationCategory(identifier: dishCategory, actions: [cook, later, skip], intentIdentifiers: []),
            UNNotificationCategory(identifier: shopCategory, actions: [toList, later, skip], intentIdentifiers: []),
            UNNotificationCategory(identifier: plainCategory, actions: [later, skip], intentIdentifiers: []),
        ])
    }

    /// Планирует заново. Возвращает (на главном потоке не гарантирован) — блюда по дням считаются синхронно.
    @discardableResult
    static func reschedule(_ data: AppData) -> [PlannedNotification] {
        guard data.notifications else { return [] }
        registerCategories()
        let plan = SmartNotify.plan(data)
        let center = UNUserNotificationCenter.current()
        center.getPendingNotificationRequests { reqs in
            // отложенные «через час» не трогаем
            let old = reqs.map(\.identifier).filter { $0.hasPrefix(prefix) && !$0.hasPrefix(prefix + "later.") }
            center.removePendingNotificationRequests(withIdentifiers: old)
            let cal = Calendar.current
            for n in plan {
                let content = UNMutableNotificationContent()
                content.title = n.title
                content.body = n.body
                content.sound = .default
                content.categoryIdentifier = n.recipe != nil ? dishCategory : n.shopping.isEmpty ? plainCategory : shopCategory
                var info: [String: Any] = ["shopping": n.shopping]
                if let r = n.recipe { info["recipe"] = r }
                content.userInfo = info
                let comps = cal.dateComponents([.year, .month, .day, .hour, .minute], from: n.fire)
                let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
                center.add(UNNotificationRequest(identifier: n.id, content: content, trigger: trigger))
            }
        }
        return plan
    }

    static func later(_ content: UNNotificationContent) {
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 3600, repeats: false)
        UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: prefix + "later." + UUID().uuidString, content: content, trigger: trigger))
    }

    /// Просим iOS разбудить приложение примерно через 8 часов, чтобы уведомления не устаревали.
    static func scheduleBackgroundRefresh() {
        let request = BGAppRefreshTaskRequest(identifier: refreshTask)
        request.earliestBeginDate = Date(timeIntervalSinceNow: 8 * 3600)
        try? BGTaskScheduler.shared.submit(request)
    }
}

/// Нажатия на уведомления и их кнопки.
final class NotifyDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = NotifyDelegate()
    /// Что сделать, когда приложение готово (холодный запуск по кнопке «Готовить»)
    private var pending: [(String, UNNotificationContent)] = []
    private weak var store: AppStore?

    func attach(_ store: AppStore) {
        self.store = store
        let queued = pending
        pending = []
        queued.forEach { handle($0.0, $0.1) }
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification,
                                withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        completionHandler([.banner, .sound])
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse,
                                withCompletionHandler completionHandler: @escaping () -> Void) {
        let action = response.actionIdentifier
        let content = response.notification.request.content
        DispatchQueue.main.async {
            self.handle(action, content)
            completionHandler()
        }
    }

    private func handle(_ action: String, _ content: UNNotificationContent) {
        if action == "later" { Reminders.later(content); return }
        guard let store else { pending.append((action, content)); return }
        switch action {
        case "skip":
            store.skipNotificationsToday()
        case "toList":
            store.addShopping(content.userInfo["shopping"] as? [String] ?? [])
            store.saveNow()
        case "cook", UNNotificationDefaultActionIdentifier:
            if let name = content.userInfo["recipe"] as? String, let r = FoodDB.shared.recipeByName[name] {
                store.cookRequest = r
            }
        default: break
        }
    }
}
