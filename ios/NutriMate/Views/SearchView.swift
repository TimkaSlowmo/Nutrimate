import SwiftUI

struct SearchView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var query: String
    /// Открыт листом (например, «Найти вручную» после фото) — с кнопкой «Готово»
    private let inSheet: Bool
    @State private var category: String?
    @State private var logFood: Food?
    @State private var addFood: Food?
    @State private var quickAdd = false
    @FocusState private var focused: Bool

    private let suggestions = ["Kurt", "Baursaks", "Kazy", "Shubat", "Kumys", "Irimshik", "Milk", "Eggs", "Banana", "Chicken Breast", "Tomato", "Bread"]

    /// Сначала то, что человек часто добавляет (внутри равных — порядок поиска).
    private var results: [Food] {
        let found = store.db.search(query, category: category)
        let score = store.habits.scores()
        guard !score.isEmpty, !found.isEmpty else { return found }
        // точное совпадение названия остаётся первым
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        let exact = found.filter { $0.name.lowercased() == q || N($0.name).lowercased() == q }
        let rest = found.filter { !exact.contains($0) }
        let usual = rest.filter { score[$0.name] != nil }.sorted { score[$0.name]! > score[$1.name]! }
        return exact + usual + rest.filter { score[$0.name] == nil }
    }

    init(initialQuery: String = "", inSheet: Bool = false) {
        _query = State(initialValue: initialQuery)
        self.inSheet = inSheet
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    searchField
                    categories
                    if query.isEmpty && category == nil {
                        home
                    } else {
                        list
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 20)
            }
            .scrollDismissesKeyboard(.immediately)
            .background(LiveBackground())
            .navigationTitle(inSheet ? L("Search") : L("Add products"))
            .toolbar {
                if inSheet { ToolbarItem(placement: .confirmationAction) { Button(L("Done")) { dismiss() } } }
            }
            .sheet(item: $logFood) { f in LogFoodSheet(food: f) }
            .sheet(item: $addFood) { f in AddFoodSheet(food: f) }
            .sheet(isPresented: $quickAdd) { QuickAddView() }
        }
    }

    private var searchField: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass").foregroundStyle(Color.burgundy)
            TextField(L("Search {0} products…", store.db.foods.count), text: $query)
                .focused($focused)
                .autocorrectionDisabled()
                .submitLabel(.search)
            if !query.isEmpty {
                Button { query = "" } label: { Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary) }
            }
        }
        .padding(14)
        .background(Color.glassFill, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Color.paper.opacity(0.85), lineWidth: 1))
    }

    private var categories: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                Button { pick(nil) } label: { Chip(text: L("All"), selected: category == nil) }
                ForEach(store.db.categories, id: \.self) { c in
                    Button { pick(c) } label: { Chip(text: "\(FoodDB.catEmoji[c] ?? "🍽️") \(N(c))", selected: category == c) }
                }
            }
            .buttonStyle(.plain)
            .padding(.vertical, 2)
        }
    }

    private func pick(_ c: String?) {
        UISelectionFeedbackGenerator().selectionChanged()
        withAnimation(.spring(response: 0.35, dampingFraction: 0.75)) { category = (category == c ? nil : c) }
    }

    private var home: some View {
        VStack(alignment: .leading, spacing: 14) {
            quickAddCard
            let usual = store.habits.frequent(10).compactMap { store.db.byName[$0] }
            SectionTitle(text: usual.count >= 4 ? L("You often add") : L("Popular in Almaty 🇰🇿"))
            FlowChips(items: usual.count >= 4 ? usual : suggestions.compactMap { store.db.byName[$0] }) { f in
                store.add(f, storage: store.habits.usualStorage(f.name))
            }
            SectionTitle(text: L("Categories"))
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 100), spacing: 10)], spacing: 10) {
                ForEach(store.db.categories, id: \.self) { c in
                    Button { pick(c) } label: {
                        VStack(spacing: 6) {
                            Text(FoodDB.catEmoji[c] ?? "🍽️").font(.system(size: 34))
                            Text(N(c)).font(.caption.weight(.semibold)).foregroundStyle(Color.burgundy).lineLimit(1).minimumScaleFactor(0.7)
                            Text("\(store.db.foods.filter { $0.category == c }.count)").font(.caption2).foregroundStyle(.secondary)
                        }
                        .glassCard(radius: 18, padding: 12)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    /// Вход в «список или чек» (v30): бордовая карточка как у плана на Рецептах.
    private var quickAddCard: some View {
        Button { quickAdd = true } label: {
            HStack(spacing: 12) {
                Image(systemName: "doc.text.viewfinder")
                    .font(.title2).foregroundStyle(Color.cream)
                    .frame(width: 44, height: 44)
                    .background(Circle().fill(Color.white.opacity(0.14)))
                VStack(alignment: .leading, spacing: 2) {
                    Text(L("Add a list or receipt")).font(.headline).foregroundStyle(Color.cream)
                    Text(L("Type \"2 eggs, milk, bread\", snap the receipt or the groceries — everything goes in at once"))
                        .font(.caption).foregroundStyle(Color.cream.opacity(0.8)).multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").font(.subheadline.bold()).foregroundStyle(Color.cream.opacity(0.7))
            }
            .padding(14)
            .background(
                RoundedRectangle(cornerRadius: 20, style: .continuous)
                    .fill(LinearGradient(colors: [.brandLight, .brand], startPoint: .topLeading, endPoint: .bottomTrailing))
            )
        }
        .buttonStyle(.plain)
    }

    private var list: some View {
        let r = results
        return LazyVStack(alignment: .leading, spacing: 8) {
            Text(r.isEmpty ? L("Nothing found 🤔 Try another word.") : L("{0} found", r.count))
                .font(r.isEmpty ? .body : .caption)
                .font(.caption).foregroundStyle(.secondary)
            ForEach(r.prefix(300)) { f in
                FoodRow(food: f, count: store.count(of: f.name), onAdd: { store.add(f) }, onRemove: { store.decrementAny(f.name) })
                    .onTapGesture { addFood = f }
                    .contextMenu {
                        Button { store.add(f) } label: { Label(L("Add to fridge"), systemImage: "refrigerator") }
                        Button { logFood = f } label: { Label(L("Log as eaten…"), systemImage: "fork.knife") }
                        Button { store.addShopping([f.name]) } label: { Label(L("Add to shopping list"), systemImage: "cart") }
                    }
            }
        }
    }
}

struct FoodRow: View {
    let food: Food
    var count = 0
    let onAdd: () -> Void
    var onRemove: () -> Void = {}
    @State private var pressed = false

    var body: some View {
        HStack(spacing: 12) {
            EmojiBadge(emoji: food.emoji, name: food.name, size: 42)
            VStack(alignment: .leading, spacing: 2) {
                Text(N(food.name)).font(.body.weight(.semibold)).foregroundStyle(Color.burgundy)
                Text(L("{0} kcal · keeps {1} · {2}", food.kcal, shelfText(food.shelf), FoodDB.defaultStorage(food).emoji))
                    .font(.caption).foregroundStyle(.secondary)
            }
            Spacer()
            if count > 0 {
                HStack(spacing: 0) {
                    Button { onRemove() } label: { Image(systemName: "minus").font(.headline).frame(width: 38, height: 38) }
                        .accessibilityLabel(L("One less"))
                    Text(PackInfo.of(food).countText(count)).font(.subheadline.weight(.bold)).monospacedDigit().frame(minWidth: 26)
                        .lineLimit(1).fixedSize()
                        .contentTransition(.numericText())
                    Button { onAdd() } label: { Image(systemName: "plus").font(.headline).frame(width: 38, height: 38) }
                        .accessibilityLabel(L("One more"))
                }
                .foregroundStyle(Color.cream)
                .background(Capsule().fill(Color.brand))
                .buttonStyle(.plain)
            } else {
                Button {
                    pressed = true
                    onAdd()
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.4)) { pressed = false }
                } label: {
                    Image(systemName: "plus")
                        .font(.headline)
                        .foregroundStyle(Color.cream)
                        .frame(width: 40, height: 40)
                        .background(Circle().fill(Color.brand))
                        .scaleEffect(pressed ? 0.7 : 1)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L("Add {0}", N(food.name)))
            }
        }
        .glassCard(radius: 16, padding: 10)
    }
}

func shelfText(_ d: Int) -> String {
    if d >= 365 { return L("{0} yr", d / 365) }
    if d >= 60 { return L("{0} mo", d / 30) }
    if d >= 14 { return L("{0} wk", d / 7) }
    return L("{0} d", d)
}

/// Чипсы-подсказки, переносящиеся на новую строку.
struct FlowChips: View {
    let items: [Food]
    let onTap: (Food) -> Void
    var body: some View {
        FlowLayout(spacing: 8) {
            ForEach(items) { f in
                Button { onTap(f) } label: { Chip(text: "\(f.emoji) \(N(f.name))  ＋") }
                    .buttonStyle(.plain)
            }
        }
    }
}

struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxW = proposal.width ?? 360
        var x: CGFloat = 0, y: CGFloat = 0, rowH: CGFloat = 0, widest: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x + s.width > maxW && x > 0 {
                x = 0
                y += rowH + spacing
                rowH = 0
            }
            x += s.width + spacing
            rowH = max(rowH, s.height)
            widest = max(widest, x - spacing)
        }
        return CGSize(width: min(maxW, widest), height: y + rowH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, rowH: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x + s.width > bounds.maxX && x > bounds.minX {
                x = bounds.minX
                y += rowH + spacing
                rowH = 0
            }
            v.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(s))
            x += s.width + spacing
            rowH = max(rowH, s.height)
        }
    }
}

/// Записать съеденное в дневник без добавления в холодильник.
struct LogFoodSheet: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let food: Food
    @State private var grams = 100

    var body: some View {
        VStack(spacing: 16) {
            EmojiBadge(emoji: food.emoji, name: food.name, size: 80)
            Text(N(food.name)).font(.title2.bold()).foregroundStyle(Color.burgundy)
            Stepper(L("{0} g · {1} kcal", grams, food.kcal * grams / 100), value: $grams, in: 10...2000, step: 10)
                .padding(.horizontal)
            Button(L("Log as eaten")) { store.logFood(food, grams: grams); dismiss() }
                .buttonStyle(PrimaryButtonStyle())
                .padding(.horizontal)
        }
        .padding()
        .presentationDetents([.height(320)])
    }
}

/// Добавление с настройками: место хранения, срок, количество.
struct AddFoodSheet: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let food: Food
    @State private var storage: StorageKind = .fridge
    @State private var days = 7
    @State private var count = 1
    @State private var ready = false

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    HStack(spacing: 14) {
                        EmojiBadge(emoji: food.emoji, name: food.name, size: 64)
                        VStack(alignment: .leading, spacing: 3) {
                            Text(N(food.name)).font(.title3.bold()).foregroundStyle(Color.burgundy)
                            Text(L("{0} · {1} kcal / 100 g", N(food.category), food.kcal)).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                }
                Section(L("Where and how long")) {
                    Picker(L("Stored in"), selection: $storage) {
                        ForEach(StorageKind.allCases) { s in Text("\(s.emoji) \(L(s.title))").tag(s) }
                    }
                    .pickerStyle(.segmented)
                    Stepper(L("Keeps for {0}", Lp(days, "day|days")), value: $days, in: 1...730)
                }
                Section(L("How much")) {
                    Stepper(value: $count, in: 1...99) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(PackInfo.of(food).countText(count)).font(.title2.weight(.bold)).foregroundStyle(Color.burgundy)
                            Text(totalText).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                    HStack(spacing: 8) {
                        ForEach([1, 2, 5, 10], id: \.self) { n in
                            Button { count = n } label: { Chip(text: "\(n)", selected: count == n).frame(maxWidth: .infinity) }
                                .buttonStyle(.plain)
                        }
                    }
                }
                Section {
                    Button(storage == .fridge ? L("Add to fridge") : storage == .freezer ? L("Add to freezer") : L("Add to pantry")) {
                        store.add(food, days: days, storage: storage, count: count)
                        dismiss()
                    }
                    .bold()
                    Button(L("Add to shopping list")) {
                        store.addShopping([food.name])
                        dismiss()
                    }
                }
            }
            .scrollContentBackground(.hidden)
            .background(Color.appBackground)
            .navigationTitle(L("Add product"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("Cancel")) { dismiss() } } }
            .onAppear {
                guard !ready else { return }
                ready = true
                storage = store.habits.usualStorage(food.name) ?? FoodDB.defaultStorage(food)
                days = storage == .freezer && FoodDB.canFreeze(food) ? max(food.shelf, 90) : food.shelf
                count = store.habits.usualQty(food.name) ?? 1
            }
            .onChange(of: storage) { _, s in
                if s == .freezer && FoodDB.canFreeze(food) { days = max(days, 90) }
                else if s != .freezer && days == 90 { days = food.shelf }
            }
        }
        .presentationDetents([.large])
    }

    /// «1 уп. = 1 кг · всего 2 кг»
    private var totalText: String {
        let i = PackInfo.of(food)
        return L("1 = {0} · total {1}", i.sizeText(), i.sizeText(i.size * count))
    }
}
