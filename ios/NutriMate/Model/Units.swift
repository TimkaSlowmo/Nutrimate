import Foundation

// MARK: - Единицы количества (жалоба 20.11, п. 7): «2 шт.», «2 × 1 кг», «1 бут.»
// Тип и размер упаковки выводятся из базы (название и категория); человек может выбрать другой размер.

enum UnitKind: String {
    case piece, pack, bottle, can, jar, bunch, portion
}

struct PackInfo: Equatable {
    var unit: UnitKind
    /// Сколько в одной штуке / упаковке: граммы или миллилитры
    var size: Int
    var liquid = false

    /// Размеры, которые предлагаются на выбор (для штучных и порций — нет)
    var choices: [Int] {
        let base: [Int]
        switch unit {
        case .piece, .portion, .bunch: return []
        case .bottle: base = [250, 500, 1000, 1500, 2000]
        case .can: base = [185, 250, 400, 800]
        case .jar: base = [200, 350, 500, 1000]
        case .pack: base = size < 150 ? [30, 50, 100, 200] : [100, 200, 500, 1000, 2000]
        }
        return Array(Set(base + [size])).sorted()
    }

    private static let liquidWords: Set<String> = ["Milk", "Kefir", "Juice", "Water", "Ayran", "Kumys", "Shubat", "Lemonade", "Cola", "Soda", "Broth", "Stock", "Nectar", "Kvass", "Smoothie", "Wine", "Beer"]
    private static let smallBottleWords: Set<String> = ["Oil", "Vinegar", "Sauce", "Syrup", "Dressing", "Ketchup"]
    private static let jarWords: Set<String> = ["Jam", "Honey", "Paste", "Spread", "Mustard", "Mayonnaise", "Preserves", "Marmalade", "Tahini", "Pesto"]
    private static let herbs: Set<String> = ["Parsley", "Dill", "Cilantro", "Basil", "Mint", "Green Onion", "Chives", "Rosemary", "Thyme", "Sorrel", "Tarragon", "Oregano", "Sage", "Lemongrass"]
    private static let leafy: [String] = ["Spinach", "Lettuce", "Arugula", "Salad", "Greens", "Sprouts", "Microgreens", "Kale", "Watercress", "Mushroom", "Cherry Tomato", "Green Beans", "Peas", "Brussels"]

    /// Правило по продукту базы.
    static func of(_ f: Food) -> PackInfo {
        let n = f.name
        let last = String(n.split(separator: " ").last ?? Substring(n))
        if let w = Ing.pieceGrams[n] { return PackInfo(unit: .piece, size: Int(w)) }
        if n.hasSuffix("Eggs") && f.category != "Canned" { return PackInfo(unit: .piece, size: 60) }
        if herbs.contains(n) && f.category != "Spices" { return PackInfo(unit: .bunch, size: 50) }
        if f.category == "Canned" || n.hasPrefix("Canned ") { return PackInfo(unit: .can, size: n.contains("Tuna") || n.contains("Sardine") ? 185 : 400) }
        if liquidWords.contains(last) { return PackInfo(unit: .bottle, size: 1000, liquid: true) }
        if smallBottleWords.contains(last) { return PackInfo(unit: .bottle, size: 500, liquid: true) }
        if jarWords.contains(last) || n.hasSuffix("Butter") && n != "Butter" { return PackInfo(unit: .jar, size: 350) }
        switch f.category {
        case "Drinks":
            // чай, кофе и какао покупают пачками, остальное — бутылками
            if n.contains("Tea") || n.contains("Coffee") || n.contains("Cocoa") || n.contains("Matcha") || n.contains("Chicory") { return PackInfo(unit: .pack, size: 100) }
            return PackInfo(unit: .bottle, size: 1000, liquid: true)
        case "Fruits": return PackInfo(unit: .piece, size: 150)
        case "Berries": return PackInfo(unit: .pack, size: 250)
        case "Vegetables":
            if leafy.contains(where: { n.contains($0) }) { return PackInfo(unit: .pack, size: 200) }
            return PackInfo(unit: .piece, size: 200)
        case "Grains":
            if n.contains("Pasta") || n.contains("Spaghetti") || n.contains("Noodle") || n.contains("Oat") || n.contains("Penne") { return PackInfo(unit: .pack, size: 500) }
            return PackInfo(unit: .pack, size: 1000)
        case "Bakery":
            if n.contains("Bread") || n.contains("Loaf") || n.contains("Baguette") { return PackInfo(unit: .piece, size: 400) }
            return PackInfo(unit: .piece, size: 80)
        case "Dairy":
            if n.contains("Cheese") { return PackInfo(unit: .pack, size: 200) }
            if n == "Butter" { return PackInfo(unit: .pack, size: 180) }
            if n.contains("Yogurt") || n.contains("Cream") { return PackInfo(unit: .pack, size: 200) }
            return PackInfo(unit: .pack, size: 500)
        case "Meat": return PackInfo(unit: .pack, size: 500)
        case "Seafood": return PackInfo(unit: .pack, size: 400)
        case "Spices": return PackInfo(unit: .pack, size: 50)
        case "Sweets", "Snacks": return PackInfo(unit: .pack, size: 100)
        case "Pantry":
            if n.contains("Sugar") || n.contains("Salt") || n.contains("Flour") { return PackInfo(unit: .pack, size: 1000) }
            return PackInfo(unit: .pack, size: 200)
        case "Nuts & Legumes":
            if n.contains("Beans") || n.contains("Lentil") || n.contains("Chickpea") || n.contains("Peas") { return PackInfo(unit: .pack, size: 800) }
            return PackInfo(unit: .pack, size: 200)
        default: return PackInfo(unit: .pack, size: 350)
        }
    }

    /// «1 кг», «500 г», «1,5 л», «250 мл»
    func sizeText(_ value: Int? = nil) -> String {
        let v = value ?? size
        if v >= 1000 {
            let k = Double(v) / 1000
            var s = v % 1000 == 0 ? String(v / 1000) : String(format: "%.1f", k)
            if AppLang.current != .en { s = s.replacingOccurrences(of: ".", with: ",") }
            return liquid ? L("{0} l", s) : L("{0} kg", s)
        }
        return liquid ? L("{0} ml", v) : L("{0} g", v)
    }

    /// Слово-единица с числом: «2 уп.», «3 шт.»
    func countText(_ n: Int) -> String {
        switch unit {
        case .piece: return L("{0} pcs", n)
        case .pack: return L("{0} pk", n)
        case .bottle: return L("{0} btl", n)
        case .can: return L("{0} cans", n)
        case .jar: return L("{0} jars", n)
        case .bunch: return L("{0} bunch", n)
        case .portion: return L("{0} serv.", n)
        }
    }

    /// Коротко для строки списка: штуки — «3 шт.», упаковки — «1 кг» или «2 × 1 кг».
    func amountText(_ n: Int) -> String {
        switch unit {
        case .piece, .bunch, .portion: return countText(n)
        default: return n == 1 ? sizeText() : "\(n) × \(sizeText())"
        }
    }
}

extension PantryItem {
    var packInfo: PackInfo {
        if leftover { return PackInfo(unit: .portion, size: FoodDB.shared.recipeByName[name]?.portionGrams ?? 100) }
        var i = PackInfo.of(food)
        if let p = pack, p > 0, !i.choices.isEmpty { i.size = p }
        return i
    }
}

extension PantryGroup {
    var packInfo: PackInfo { first.packInfo }
    var amountText: String { packInfo.amountText(qty) }
}
