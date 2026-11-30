import Foundation

// MARK: - Умные уведомления (жалоба 20.11, п. 15). Здесь только расчёт «что и когда» — без системных вызовов,
// поэтому его проверяют юнит-тесты. Отправкой занимается Reminders.

struct NotifySettings: Codable, Equatable {
    var expiring = true
    var meals = true
    var shopping = true
    var weekly = true
    /// Время еды в минутах от полуночи
    var breakfast = 8 * 60 + 30
    var lunch = 13 * 60
    var dinner = 19 * 60
    /// Человек сам менял время — тогда привычки его не двигают
    var mealsCustom = false
    var quietFrom = 22 * 60
    var quietTo = 8 * 60

    init() {}
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        expiring = (try? c.decodeIfPresent(Bool.self, forKey: .expiring)) ?? true
        meals = (try? c.decodeIfPresent(Bool.self, forKey: .meals)) ?? true
        shopping = (try? c.decodeIfPresent(Bool.self, forKey: .shopping)) ?? true
        weekly = (try? c.decodeIfPresent(Bool.self, forKey: .weekly)) ?? true
        breakfast = (try? c.decodeIfPresent(Int.self, forKey: .breakfast)) ?? 8 * 60 + 30
        lunch = (try? c.decodeIfPresent(Int.self, forKey: .lunch)) ?? 13 * 60
        dinner = (try? c.decodeIfPresent(Int.self, forKey: .dinner)) ?? 19 * 60
        mealsCustom = (try? c.decodeIfPresent(Bool.self, forKey: .mealsCustom)) ?? false
        quietFrom = (try? c.decodeIfPresent(Int.self, forKey: .quietFrom)) ?? 22 * 60
        quietTo = (try? c.decodeIfPresent(Int.self, forKey: .quietTo)) ?? 8 * 60
    }

    /// Тихие часы (могут переходить через полночь).
    func isQuiet(_ minute: Int) -> Bool {
        if quietFrom == quietTo { return false }
        return quietFrom < quietTo ? (minute >= quietFrom && minute < quietTo) : (minute >= quietFrom || minute < quietTo)
    }
}

enum NotifyKind: String { case expiring, meal, shopping, weekly }

struct PlannedNotification: Identifiable, Equatable {
    var id: String
    var day: String
    var fire: Date
    var kind: NotifyKind
    var title: String
    var body: String
    var recipe: String? = nil
    var shopping: [String] = []
}

enum SmartNotify {
    static let perDay = 3
    static let horizon = 4

    static func dayKey(_ d: Date) -> String {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: d)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }

    /// Все уведомления на ближайшие дни. Уже прошедшие сегодняшние тоже считаются (в лимит), но не возвращаются.
    static func plan(_ data: AppData, now: Date = Date(), recipes: [Recipe] = FoodDB.shared.recipes) -> [PlannedNotification] {
        let cal = Calendar.current
        let today = cal.startOfDay(for: now)
        let st = data.notify
        let habits = Habits(events: data.memory, now: now)
        let yesterdayKey = dayKey(cal.date(byAdding: .day, value: -1, to: today) ?? today)
        var previous = Set(data.plannedDishes[yesterdayKey] ?? [])
        var out: [PlannedNotification] = []
        var shoppingPlanned = false

        for offset in 0..<horizon {
            guard let day = cal.date(byAdding: .day, value: offset, to: today),
                  let tomorrow = cal.date(byAdding: .day, value: 1, to: day) else { continue }
            let key = dayKey(day)
            // что к этому дню ещё не испортилось
            let alive = data.pantry.filter { $0.storage == .freezer || cal.startOfDay(for: $0.expiry) >= day }
            let have = Set(alive.map(\.name))
            let risk = alive.filter { $0.storage != .freezer }
            let todayItems = risk.filter { cal.isDate($0.expiry, inSameDayAs: day) }
            let tomorrowItems = risk.filter { cal.isDate($0.expiry, inSameDayAs: tomorrow) }
            var used: Set<String> = []
            var items: [(rank: Int, n: PlannedNotification)] = []

            func at(_ minute: Int) -> Date? { cal.date(bySettingHour: minute / 60, minute: minute % 60, second: 0, of: day) }
            func dish(rescuing: [PantryItem], breakfast: Bool) -> Recipe? {
                let r = bestDish(recipes, have: have, rescue: Set(rescuing.map(\.name)), avoid: previous.union(used),
                                 dislikes: data.dislikes, cooked: habits.cookedBonus(), breakfast: breakfast)
                if let r { used.insert(r.name) }
                return r
            }
            func add(_ rank: Int, _ minute: Int, _ kind: NotifyKind, _ tag: String, _ title: String, _ body: String, recipe: String? = nil, shopping: [String] = []) {
                guard !st.isQuiet(minute), let fire = at(minute) else { return }
                items.append((rank, PlannedNotification(id: "nutrimate.smart.\(key).\(tag)", day: key, fire: fire, kind: kind,
                                                       title: title, body: body, recipe: recipe, shopping: shopping)))
            }

            // 1) портится сегодня — утром, портится завтра — вечером накануне
            if st.expiring {
                if !todayItems.isEmpty {
                    let minute = max(9 * 60, st.isQuiet(9 * 60) ? st.quietTo : 9 * 60)
                    let (t, b, r) = expiringText(todayItems, tomorrow: false, dish: dish(rescuing: todayItems, breakfast: true))
                    add(0, minute, .expiring, "today", t, b, recipe: r)
                }
                if !tomorrowItems.isEmpty {
                    let minute = min(17 * 60 + 30, st.dinner - 60)
                    let (t, b, r) = expiringText(tomorrowItems, tomorrow: true, dish: dish(rescuing: tomorrowItems, breakfast: false))
                    add(1, minute, .expiring, "tomorrow", t, b, recipe: r)
                }
            }
            // 2) время еды — только если есть из чего готовить
            if st.meals {
                let times: [(String, String, Int, Int)] = [
                    ("dinner", LK("Dinner idea"), st.mealsCustom ? st.dinner : habits.mealMinutes(from: 17 * 60, to: 22 * 60) ?? st.dinner, 2),
                    ("lunch", LK("Lunch idea"), st.mealsCustom ? st.lunch : habits.mealMinutes(from: 11 * 60, to: 16 * 60) ?? st.lunch, 3),
                    ("breakfast", LK("Breakfast idea"), st.mealsCustom ? st.breakfast : habits.mealMinutes(from: 6 * 60, to: 11 * 60) ?? st.breakfast, 5),
                ]
                for (tag, heading, minute, rank) in times {
                    // рядом уже есть напоминание о продуктах — второе за час не нужно
                    guard let fire = at(minute), !st.isQuiet(minute),
                          !items.contains(where: { abs($0.n.fire.timeIntervalSince(fire)) < 100 * 60 }),
                          items.count < perDay,
                          let r = dish(rescuing: todayItems + tomorrowItems, breakfast: tag == "breakfast") else { continue }
                    add(rank, minute, .meal, tag, "\(r.emoji) \(L(heading)): \(N(r.name))",
                        L("{0} — everything is at home. Cook it?", r.time), recipe: r.name)
                }
            }
            // 3) пора докупить — не чаще одного раза за весь план
            if st.shopping && !shoppingPlanned && offset <= 1 {
                let missing = habits.shoppingSuggestions(atHome: have, inList: data.shopping, count: 3)
                if risk.count < 3 || missing.count >= 2 {
                    if !missing.isEmpty {
                        let before = items.count
                        add(4, 17 * 60, .shopping, "shop", L("🛒 Time to restock"),
                            L("You usually buy: {0}. Add to the list?", missing.map { N($0) }.joined(separator: ", ")), shopping: missing)
                        shoppingPlanned = items.count > before
                    }
                }
            }
            // 4) итог недели — воскресенье вечером, только если есть чем гордиться
            if st.weekly && cal.component(.weekday, from: day) == 1 {
                let since = cal.date(byAdding: .day, value: -6, to: day) ?? day
                let saved = data.events.filter { $0.kind == .rescued && $0.date >= since }
                if !saved.isEmpty {
                    add(2, 18 * 60 + 15, .weekly, "week", L("🌱 Your week"),
                        L("You rescued {0} and saved about {1}. Nice work!", Lp(saved.count, "product|products"), Money(saved.reduce(0) { $0 + $1.money })))
                }
            }

            let chosen = items.sorted { $0.rank < $1.rank }.prefix(perDay).map(\.n).sorted { $0.fire < $1.fire }
            previous = Set(chosen.compactMap(\.recipe))
            if key != data.notifySkipDay { out += chosen.filter { $0.fire > now } }
        }
        return out
    }

    /// Блюдо, которое можно приготовить прямо сейчас: всё есть дома, лучше то, что спасает скоропорт.
    static func bestDish(_ recipes: [Recipe], have: Set<String>, rescue: Set<String>, avoid: Set<String>,
                         dislikes: [String], cooked: [String: Int], breakfast: Bool) -> Recipe? {
        let morning = ["Eggs", "Oats", "Yogurt", "White Bread", "Banana", "Milk"]
        var best: (Recipe, Int)?
        for r in recipes where !avoid.contains(r.name) && r.missing(have).isEmpty {
            if r.ingredients.contains(where: { i in dislikes.contains { i.name.lowercased().contains($0) } }) { continue }
            var score = r.ingredients.filter { rescue.contains($0.name) }.count * 100 + (cooked[r.name] ?? 0) + r.ingredients.count
            if breakfast { score += r.ingredients.filter { morning.contains($0.name) }.count * 15 }
            if best == nil || score > best!.1 { best = (r, score) }
        }
        return best?.0
    }

    private static func expiringText(_ items: [PantryItem], tomorrow: Bool, dish: Recipe?) -> (String, String, String?) {
        let what = list(items)
        let title = tomorrow ? L("Expires tomorrow: {0}", what) : L("Eat today: {0}", what)
        // блюдо называем, только если оно действительно спасает эти продукты
        if let r = dish, r.ingredients.contains(where: { i in items.contains { $0.name == i.name } }) {
            return (title, L("{0} {1}, {2} — Nutrik says: shall we cook it?", r.emoji, N(r.name), r.time), r.name)
        }
        return (title, tomorrow ? L("Plan it for dinner or freeze it tonight ❄️ — Nutrik") : L("A quick snack saves it — or freeze it ❄️ — Nutrik"), nil)
    }

    private static func list(_ items: [PantryItem]) -> String {
        var names: [String] = []
        for i in items where !names.contains("\(i.emoji) \(N(i.name))") { names.append("\(i.emoji) \(N(i.name))") }
        if names.count <= 2 { return names.joined(separator: ", ") }
        return names.prefix(2).joined(separator: ", ") + " +\(names.count - 2)"
    }
}
