import SwiftUI

/// Настройки умных уведомлений: что присылать, во сколько еда, тихие часы.
struct NotifySettingsView: View {
    @EnvironmentObject var store: AppStore

    private var preview: [PlannedNotification] {
        var d = store.data
        d.notifySkipDay = ""
        return Array(SmartNotify.plan(d).prefix(4))
    }

    var body: some View {
        Form {
            Section {
                Toggle(L("Smart notifications"), isOn: Binding(get: { store.data.notifications }, set: { store.setNotifications($0) }))
                    .font(.headline)
            } footer: {
                Text(L("Each one names a dish you can cook right now. At most 3 a day, nothing at night, silence when there is nothing useful to say."))
            }
            if store.data.notifications || UIShot.enabled {
                Section(L("What to send")) {
                    toggle(L("Food about to expire"), L("The evening before and in the morning"), $store.data.notify.expiring)
                    toggle(L("Meal ideas"), L("Breakfast, lunch and dinner from what you have"), $store.data.notify.meals)
                    toggle(L("Time to restock"), L("Things you usually buy that ran out"), $store.data.notify.shopping)
                    toggle(L("Weekly result"), L("Sunday: how much food and money you saved"), $store.data.notify.weekly)
                }
                Section {
                    time(L("Breakfast"), \.breakfast, meal: true)
                    time(L("Lunch"), \.lunch, meal: true)
                    time(L("Dinner"), \.dinner, meal: true)
                    if store.data.notify.mealsCustom {
                        Button(L("Follow my habits again")) { store.data.notify.mealsCustom = false }
                    }
                } header: {
                    Text(L("Meal times"))
                } footer: {
                    Text(store.data.notify.mealsCustom ? L("Your own times.") : L("Until you change them, Nutrik adjusts to when you usually eat."))
                }
                Section(L("Quiet hours")) {
                    time(L("From"), \.quietFrom, meal: false)
                    time(L("Until"), \.quietTo, meal: false)
                }
                Section(L("Coming up")) {
                    if preview.isEmpty {
                        Text(L("Nothing planned — add products and Nutrik will suggest dishes.")).foregroundStyle(.secondary)
                    }
                    ForEach(preview) { n in
                        VStack(alignment: .leading, spacing: 3) {
                            Text(n.fire.formatted(.dateTime.weekday(.abbreviated).hour().minute().locale(store.data.language.locale)))
                                .font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                            Text(n.title).font(.subheadline.weight(.semibold)).foregroundStyle(Color.burgundy)
                            Text(n.body).font(.caption).foregroundStyle(.secondary)
                        }
                        .padding(.vertical, 2)
                    }
                }
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.appBackground)
        .contentMargins(.bottom, 100, for: .scrollContent)
        .navigationTitle(L("Notifications"))
        .navigationBarTitleDisplayMode(.inline)
    }

    private func toggle(_ title: String, _ sub: String, _ value: Binding<Bool>) -> some View {
        Toggle(isOn: value) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                Text(sub).font(.caption).foregroundStyle(.secondary)
            }
        }
    }

    private func time(_ title: String, _ key: WritableKeyPath<NotifySettings, Int>, meal: Bool) -> some View {
        DatePicker(title, selection: Binding(
            get: {
                let m = store.data.notify[keyPath: key]
                return Calendar.current.date(bySettingHour: m / 60, minute: m % 60, second: 0, of: Date()) ?? Date()
            },
            set: { date in
                let c = Calendar.current.dateComponents([.hour, .minute], from: date)
                var s = store.data.notify
                s[keyPath: key] = (c.hour ?? 0) * 60 + (c.minute ?? 0)
                if meal { s.mealsCustom = true }
                store.data.notify = s
            }), displayedComponents: .hourAndMinute)
    }
}

/// Спокойное предложение включить уведомления — после первого добавленного продукта, а не на старте.
struct NotifyAskCard: View {
    @EnvironmentObject var store: AppStore

    static func shouldShow(_ d: AppData) -> Bool {
        !d.notifyAsked && !d.notifications && !d.pantry.isEmpty && d.profile.tutorialDone
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: "bell.badge.fill").font(.title2).foregroundStyle(Color.burgundy)
                VStack(alignment: .leading, spacing: 4) {
                    Text(L("Remind you before food spoils?")).font(.headline).foregroundStyle(Color.burgundy)
                    Text(L("I'll send a dish you can cook from what's at home. Up to 3 a day, never at night."))
                        .font(.subheadline).foregroundStyle(.secondary).fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 0)
            }
            HStack(spacing: 10) {
                Button(L("Turn on")) { store.setNotifications(true) }.buttonStyle(PrimaryButtonStyle())
                Button(L("Not now")) { withAnimation { store.data.notifyAsked = true } }.buttonStyle(SoftButtonStyle())
            }
        }
        .glassCard()
    }
}
