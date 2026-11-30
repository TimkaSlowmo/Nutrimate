import SwiftUI
import UserNotifications

@main
struct NutriMateApp: App {
    @StateObject private var store = AppStore()
    @Environment(\.scenePhase) private var scenePhase

    init() {
        UNUserNotificationCenter.current().delegate = NotifyDelegate.shared
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
                .fontDesign(.serif)
                .tint(.burgundy)
                .preferredColorScheme(store.data.appearance.scheme)
                .onAppear {
                    NotifyDelegate.shared.attach(store)
                    FPSProbe.shared.startLater()
                }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase != .active { store.saveNow() } // гарантированно сохраняем при сворачивании
            if phase == .active { store.refreshReminders() }
            if phase == .background { Reminders.scheduleBackgroundRefresh() }
        }
        .backgroundTask(.appRefresh(Reminders.refreshTask)) {
            await MainActor.run {
                Reminders.scheduleBackgroundRefresh()
                if let saved = AppStore.loadSaved() {
                    AppLang.current = saved.language
                    AppCurrency.current = saved.effectiveCurrency
                    Reminders.reschedule(saved)
                }
            }
        }
    }
}
