import Foundation

// MARK: - Личная память (жалоба 20.11, п. 14): приложение подстраивается под человека.
// Всё хранится только на телефоне (в том же файле Application Support) и никуда не отправляется.

struct MemoryEvent: Codable, Hashable {
    /// "add" — положил домой, "eat" — съел, "waste" — выбросил, "cook" — приготовил (name — рецепт)
    var kind: String
    var name: String
    var qty: Int = 1
    var storage: StorageKind? = nil
    var date: Date = Date()
}

/// Что приложение помнит об одном продукте или блюде (для экрана «Что я помню»).
struct MemorySummary: Identifiable, Equatable {
    var name: String
    var added = 0, eaten = 0, wasted = 0, cooked = 0
    var last = Date.distantPast
    var id: String { name }
    var total: Int { added + eaten + wasted + cooked }
}

struct Habits {
    static let limit = 800
    let events: [MemoryEvent]
    var now = Date()

    /// Свежие действия весят больше: через 30 дней вес вдвое меньше.
    private func weight(_ e: MemoryEvent) -> Double {
        let days = max(0, now.timeIntervalSince(e.date) / 86400)
        return pow(0.5, days / 30)
    }

    /// Насколько привычен продукт (добавляет и ест).
    func scores() -> [String: Double] {
        var out: [String: Double] = [:]
        for e in events where e.kind == "add" || e.kind == "eat" {
            out[e.name, default: 0] += weight(e) * (e.kind == "add" ? 1 : 0.7)
        }
        return out
    }

    /// Самое частое — для «Частое» в поиске и подсказок.
    func frequent(_ count: Int) -> [String] {
        scores().sorted { $0.value != $1.value ? $0.value > $1.value : $0.key < $1.key }.prefix(count).map(\.key)
    }

    /// Обычное количество: медиана последних пяти добавлений.
    func usualQty(_ name: String) -> Int? {
        let q = events.filter { $0.kind == "add" && $0.name == name }.suffix(5).map(\.qty).sorted()
        return q.isEmpty ? nil : q[q.count / 2]
    }

    /// Куда человек обычно кладёт этот продукт.
    func usualStorage(_ name: String) -> StorageKind? {
        let places = events.filter { $0.kind == "add" && $0.name == name }.suffix(5).compactMap(\.storage)
        let counts = Dictionary(places.map { ($0, 1) }, uniquingKeysWith: +)
        return counts.max { $0.value < $1.value }?.key
    }

    /// Обычное время приёма пищи (минуты от полуночи) по записям «съел»; nil — пока мало данных.
    func mealMinutes(from: Int, to: Int) -> Int? {
        let cal = Calendar.current
        let times = events.filter { $0.kind == "eat" || $0.kind == "cook" }.map { e -> Int in
            let c = cal.dateComponents([.hour, .minute], from: e.date)
            return (c.hour ?? 0) * 60 + (c.minute ?? 0)
        }.filter { $0 >= from && $0 < to }.sorted()
        guard times.count >= 5 else { return nil }
        let m = times[times.count / 2]
        return (m / 15) * 15
    }

    /// Прибавка к рейтингу рецепта: уже готовил — выше.
    func cookedBonus() -> [String: Int] {
        var out: [String: Int] = [:]
        for e in events where e.kind == "cook" { out[e.name, default: 0] += 1 }
        return out.mapValues { min(3, $0) * 8 }
    }

    /// «Обычно ты покупаешь…»: добавлял хотя бы дважды, сейчас дома нет и в списке нет.
    func shoppingSuggestions(atHome: Set<String>, inList: [String], count: Int = 8) -> [String] {
        var times: [String: Int] = [:]
        for e in events where e.kind == "add" { times[e.name, default: 0] += 1 }
        return frequent(60).filter { (times[$0] ?? 0) >= 2 && !atHome.contains($0) && !inList.contains($0) }.prefix(count).map { $0 }
    }

    func summaries() -> [MemorySummary] {
        var map: [String: MemorySummary] = [:]
        for e in events {
            var s = map[e.name] ?? MemorySummary(name: e.name)
            switch e.kind {
            case "add": s.added += 1
            case "eat": s.eaten += 1
            case "waste": s.wasted += 1
            default: s.cooked += 1
            }
            s.last = max(s.last, e.date)
            map[e.name] = s
        }
        return map.values.sorted { $0.total != $1.total ? $0.total > $1.total : $0.last > $1.last }
    }
}

extension AppStore {
    var habits: Habits { Habits(events: data.memory) }

    func memorize(_ kind: String, _ name: String, qty: Int = 1, storage: StorageKind? = nil) {
        data.memory.append(MemoryEvent(kind: kind, name: name, qty: qty, storage: storage))
        if data.memory.count > Habits.limit { data.memory.removeFirst(data.memory.count - Habits.limit) }
    }

    func forget(_ name: String) { data.memory.removeAll { $0.name == name } }
    func forgetAll() { data.memory = [] }
}
