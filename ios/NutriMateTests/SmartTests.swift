import XCTest
@testable import NutriMate

/// Единицы количества, личная память и выбор блюда/повода для уведомлений.
final class SmartTests: XCTestCase {
    private let db = FoodDB.shared
    private var cal: Calendar { Calendar.current }
    /// Понедельник, 7:00
    private var now: Date { cal.date(from: DateComponents(year: 2026, month: 11, day: 30, hour: 7))! }

    private func item(_ name: String, days: Int, storage: StorageKind = .fridge) -> PantryItem {
        let f = db.byName[name]!
        return PantryItem(name: f.name, emoji: f.emoji, category: f.category, kcal: f.kcal, added: now,
                          expiry: cal.date(byAdding: .day, value: days, to: now)!, storage: storage)
    }

    private func omeletteData() -> AppData {
        var d = AppData()
        let r = db.recipeByName["Classic Omelette"]!
        d.pantry = r.ingredients.enumerated().map { item($0.element.name, days: $0.offset == 0 ? 1 : 30) }
        return d
    }

    func testUnits() {
        XCTAssertEqual(PackInfo.of(db.byName["Eggs"]!).unit, .piece)
        XCTAssertEqual(PackInfo.of(db.byName["Rice"]!), PackInfo(unit: .pack, size: 1000))
        XCTAssertEqual(PackInfo.of(db.byName["Milk"]!).unit, .bottle)
        var rice = item("Rice", days: 100)
        rice.pack = 500
        XCTAssertEqual(rice.packInfo.size, 500)
    }

    func testOldSaveGetsDefaults() throws {
        let json = #"{"pantry":[{"name":"Rice","qty":2}]}"#.data(using: .utf8)!
        let d = try JSONDecoder().decode(AppData.self, from: json)
        XCTAssertNil(d.pantry[0].pack)
        XCTAssertEqual(d.notify, NotifySettings())
        XCTAssertEqual(d.memory.map(\.name), ["Rice"])
    }

    func testPlanRespectsLimitQuietHoursAndNamesADish() {
        let plan = SmartNotify.plan(omeletteData(), now: now)
        XCTAssertFalse(plan.isEmpty)
        for (_, list) in Dictionary(grouping: plan, by: \.day) { XCTAssertLessThanOrEqual(list.count, SmartNotify.perDay) }
        let s = NotifySettings()
        for n in plan {
            let c = cal.dateComponents([.hour, .minute], from: n.fire)
            XCTAssertFalse(s.isQuiet(c.hour! * 60 + c.minute!))
            XCTAssertGreaterThan(n.fire, now)
        }
        XCTAssertTrue(plan.contains { $0.kind == .expiring && $0.recipe != nil })
    }

    func testSameDishNotTwoDaysInARow() {
        let plan = SmartNotify.plan(omeletteData(), now: now)
        let byDay = Dictionary(grouping: plan, by: \.day).mapValues { Set($0.compactMap(\.recipe)) }
        let days = byDay.keys.sorted()
        for (a, b) in zip(days, days.dropFirst()) { XCTAssertTrue(byDay[a]!.isDisjoint(with: byDay[b]!)) }
    }

    func testSilentWithNothingToSayAndSkipToday() {
        XCTAssertTrue(SmartNotify.plan(AppData(), now: now).isEmpty)
        var d = omeletteData()
        d.notifySkipDay = SmartNotify.dayKey(now)
        XCTAssertFalse(SmartNotify.plan(d, now: now).contains { $0.day == d.notifySkipDay })
    }

    func testHabits() {
        let events = (0..<3).map { _ in MemoryEvent(kind: "add", name: "Milk", qty: 2, storage: .fridge, date: now) }
            + [MemoryEvent(kind: "add", name: "Rice", date: now)]
        let h = Habits(events: events, now: now)
        XCTAssertEqual(h.frequent(1), ["Milk"])
        XCTAssertEqual(h.usualQty("Milk"), 2)
        XCTAssertEqual(h.shoppingSuggestions(atHome: [], inList: []), ["Milk"])
        XCTAssertTrue(h.shoppingSuggestions(atHome: ["Milk"], inList: []).isEmpty)
    }
}
