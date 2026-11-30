import SwiftUI

struct FridgeView: View {
    @EnvironmentObject var store: AppStore
    @Binding var tab: AppTab
    @State private var filter: StorageKind?
    @State private var openItem: PantryGroup?
    @State private var wasteItem: PantryGroup?
    @State private var quickAdd = false

    private var items: [PantryGroup] {
        store.sortedPantry.filter { filter == nil || $0.storage == filter }
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            chip(nil, L("All · {0}", store.sortedPantry.count))
                            ForEach(StorageKind.allCases) { s in
                                chip(s, "\(s.emoji) \(L(s.title)) · \(store.sortedPantry.filter { $0.storage == s }.count)")
                            }
                        }
                        .padding(.vertical, 2)
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 4, leading: 16, bottom: 4, trailing: 16))
                }

                if items.isEmpty {
                    Section {
                        VStack(spacing: 12) {
                            NutrikView(mood: .sad, size: 110)
                            Text(store.data.pantry.isEmpty ? L("Your fridge is empty") : L("Nothing here"))
                                .font(.headline).foregroundStyle(Color.burgundy)
                            Text(L("Tap ＋ Add below to put in what you have."))
                                .font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.center)
                            Button(L("Add products")) { withAnimation { tab = .search } }.buttonStyle(PrimaryButtonStyle())
                            if store.data.pantry.isEmpty {
                                Button(L("Add demo products")) { store.loadDemo() }.buttonStyle(SoftButtonStyle())
                            }
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 20)
                        .listRowBackground(Color.clear)
                    }
                } else {
                    if NotifyAskCard.shouldShow(store.data) {
                        Section {
                            NotifyAskCard().listRowBackground(Color.clear).listRowInsets(EdgeInsets(top: 0, leading: 0, bottom: 0, trailing: 0))
                        }
                    }
                    Section {
                        ForEach(items) { p in
                            Button { openItem = p } label: { PantryRow(item: p) }
                                .buttonStyle(.plain)
                                .listRowBackground(rowBackground)
                                .contextMenu {
                                    Button(role: .destructive) { withAnimation { store.delete(p.first.id) } } label: { Label(L("Delete"), systemImage: "trash") }
                                    Button { wasteItem = p } label: { Label(L("Bin"), systemImage: "trash.slash") }
                                }
                                .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                    Button(role: .destructive) { withAnimation { store.delete(p.first.id) } } label: { Label(L("Delete"), systemImage: "xmark.bin.fill") }.tint(.red)
                                    Button { wasteItem = p } label: { Label(L("Bin"), systemImage: "trash") }.tint(.badRed)
                                    if DBCanFreeze(p) {
                                        Button { store.freeze(p.first.id) } label: { Label(L("Freeze"), systemImage: "snowflake") }.tint(.blue)
                                    }
                                }
                                .swipeActions(edge: .leading, allowsFullSwipe: true) {
                                    Button { store.eat(p.first.id, grams: p.defaultGrams, finished: true) } label: { Label(p.qty > 1 ? L("Ate 1") : L("Ate it"), systemImage: "fork.knife") }
                                        .tint(.freshGreen)
                                }
                        }
                    } footer: {
                        Text(L("Swipe right — ate it · swipe left — delete, bin or freeze. Tap for details."))
                            .font(.caption)
                    }
                }
            }
            .listStyle(.insetGrouped)
            .scrollContentBackground(.hidden)
            .background(LiveBackground())
            .navigationTitle(L("My Fridge"))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { quickAdd = true } label: { Image(systemName: "doc.text.viewfinder").font(.title3) }
                        .accessibilityLabel(L("Add a list or receipt"))
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button { withAnimation { tab = .search } } label: { Image(systemName: "plus.circle.fill").font(.title2) }
                }
            }
            .sheet(item: $openItem) { p in ItemSheet(key: p.id) }
            .sheet(isPresented: $quickAdd) { QuickAddView() }
            .confirmationDialog(L("Why is it going in the bin?"), isPresented: Binding(get: { wasteItem != nil }, set: { if !$0 { wasteItem = nil } }), titleVisibility: .visible) {
                ForEach(WasteReason.allCases) { r in
                    Button(L(r.title)) {
                        if let w = wasteItem { store.throwAway(w.first.id, reason: r) }
                        wasteItem = nil
                    }
                }
                Button(L("Cancel"), role: .cancel) { wasteItem = nil }
            }
        }
    }

    private var rowBackground: some View {
        RoundedRectangle(cornerRadius: 0).fill(Color.glassFill)
    }

    private func DBCanFreeze(_ p: PantryGroup) -> Bool { p.storage != .freezer && FoodDB.canFreeze(p.food) }

    private func chip(_ s: StorageKind?, _ title: String) -> some View {
        Button {
            UISelectionFeedbackGenerator().selectionChanged()
            withAnimation(.spring(response: 0.35, dampingFraction: 0.7)) { filter = s }
        } label: { Chip(text: title, selected: filter == s) }
        .buttonStyle(.plain)
    }
}

/// Карточка продукта (строка холодильника): количество −/＋, партии, срок, место, «съел», заморозить, поделиться, выбросить.
struct ItemSheet: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let key: String
    @State private var grams = 100
    @State private var askReason = false

    var body: some View {
        NavigationStack {
            if let g = store.group(key) {
                let p = g.first
                let id = p.id
                ScrollView {
                    VStack(spacing: 16) {
                        EmojiBadge(emoji: g.emoji, name: g.name, size: 96)
                        VStack(spacing: 4) {
                            Text(N(g.name)).font(.title.bold()).foregroundStyle(Color.burgundy).multilineTextAlignment(.center)
                            if g.isLeftover, let r = FoodDB.shared.recipeByName[g.name] {
                                Text(L("🥡 Leftovers · {0} kcal / portion", r.kcal)).foregroundStyle(.secondary)
                            } else {
                                Text(L("{0} · {1} kcal / 100 g", N(g.category), g.kcal)).foregroundStyle(.secondary)
                            }
                        }

                        // Количество: одинаковые продукты сложены в одну строку
                        HStack(spacing: 14) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L("Quantity")).font(.headline).foregroundStyle(Color.burgundy)
                                Text(g.batches.count > 1 ? L("{0} · oldest goes first", Lp(g.batches.count, "batch|batches")) : amountHint(g))
                                    .font(.caption).foregroundStyle(.secondary)
                                if !g.packInfo.choices.isEmpty {
                                    Menu {
                                        ForEach(g.packInfo.choices, id: \.self) { v in
                                            Button(g.packInfo.sizeText(v)) { store.setPack(id, v) }
                                        }
                                    } label: {
                                        Label(g.packInfo.sizeText(), systemImage: "scalemass")
                                            .font(.subheadline.weight(.semibold)).foregroundStyle(Color.burgundy)
                                            .padding(.horizontal, 10).padding(.vertical, 6)
                                            .background(Capsule().fill(Color.burgundy.opacity(0.09)))
                                    }
                                    .accessibilityLabel(L("Pack size"))
                                    .padding(.top, 4)
                                }
                            }
                            Spacer()
                            qtyButton("minus") { store.decrement(key) }
                            Text(g.packInfo.countText(g.qty))
                                .font(.title2.weight(.bold).monospacedDigit())
                                .lineLimit(1).minimumScaleFactor(0.6)
                                .foregroundStyle(Color.burgundy)
                                .frame(minWidth: 52)
                                .contentTransition(.numericText())
                                .animation(.snappy, value: g.qty)
                            qtyButton("plus") { store.increment(key) }
                        }
                        .glassCard()

                        VStack(alignment: .leading, spacing: 8) {
                            Text(g.status).font(.headline).foregroundStyle(Color.freshness(g.daysLeft))
                            FreshBar(fresh: g.fresh, color: Color.freshness(g.daysLeft))
                            if g.batches.count > 1 {
                                ForEach(g.batches) { b in
                                    HStack {
                                        Text("📦 \(b.packInfo.countText(b.qty))").font(.subheadline.weight(.semibold))
                                        Spacer()
                                        Text(b.status).font(.subheadline).foregroundStyle(Color.freshness(b.daysLeft))
                                    }
                                }
                            }
                            openRow(g)
                            DatePicker(g.batches.count > 1 ? L("Oldest batch best before") : L("Best before"),
                                       selection: Binding(get: { p.expiry }, set: { store.setExpiry(id, $0) }), displayedComponents: .date)
                            Picker(L("Stored in"), selection: Binding(get: { g.storage }, set: { s in
                                store.move(id, to: s)
                                dismiss() // строка переехала (и могла сложиться с другой)
                            })) {
                                ForEach(StorageKind.allCases) { s in Text("\(s.emoji) \(L(s.title))").tag(s) }
                            }
                            .pickerStyle(.segmented)
                        }
                        .glassCard()

                        VStack(alignment: .leading, spacing: 10) {
                            Text(L("I ate some")).font(.headline).foregroundStyle(Color.burgundy)
                            Stepper(L("{0} g · {1} kcal", grams, Int(Double(g.kcal * grams) / 100)), value: $grams, in: 10...2000, step: 10)
                            HStack {
                                Button(L("Ate a part")) { store.eat(id, grams: grams, finished: false) }
                                    .buttonStyle(SoftButtonStyle())
                                Button(g.qty > 1 ? L("Finished 1") : L("Finished it")) {
                                    let last = g.qty <= 1
                                    store.eat(id, grams: grams, finished: true)
                                    if last { dismiss() }
                                }
                                .buttonStyle(PrimaryButtonStyle())
                            }
                        }
                        .glassCard()

                        // равные плитки «иконка над подписью»: длинные русские/казахские слова не рвутся посередине
                        HStack(spacing: 10) {
                            if g.storage != .freezer && FoodDB.canFreeze(g.food) {
                                Button { store.freeze(id); dismiss() } label: { tile(g.qty > 1 ? L("Freeze all") : L("Freeze"), "snowflake") }
                                    .buttonStyle(TileButtonStyle())
                            }
                            Button {
                                let last = g.qty <= 1
                                store.share(id)
                                if last { dismiss() }
                            } label: { tile(g.qty > 1 ? L("Share 1") : L("Share"), "hand.raised.fill") }
                                .buttonStyle(TileButtonStyle())
                            Button { askReason = true } label: { tile(g.qty > 1 ? L("Bin 1") : L("Bin"), "trash") }
                                .buttonStyle(TileButtonStyle())
                        }
                        Button { store.delete(id); dismiss() } label: {
                            Label(L("Delete"), systemImage: "xmark.bin.fill")
                                .font(.headline).foregroundStyle(.white)
                                .frame(maxWidth: .infinity, minHeight: 50)
                                .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Color.red))
                        }
                        .buttonStyle(.plain)
                        Text(L("Delete removes it without any statistics. You can undo."))
                            .font(.caption).foregroundStyle(.secondary).multilineTextAlignment(.center)
                    }
                    .padding(20)
                }
                .background(LiveBackground())
                .onAppear { grams = g.defaultGrams }
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("Done")) { dismiss() } } }
                .confirmationDialog(L("Why is it going in the bin?"), isPresented: $askReason, titleVisibility: .visible) {
                    ForEach(WasteReason.allCases) { r in
                        Button(L(r.title)) {
                            let last = g.qty <= 1
                            store.throwAway(id, reason: r)
                            if last { dismiss() }
                        }
                    }
                }
            } else {
                Text(L("This product is gone 🍽️")).onAppear { dismiss() }
            }
        }
        .presentationDetents([.large])
    }

    /// «1 уп. = 1 кг», «1 шт. ≈ 60 г»
    private func amountHint(_ g: PantryGroup) -> String {
        let i = g.packInfo
        let one = i.unit == .piece || i.unit == .portion || i.unit == .bunch ? "≈ " + i.sizeText() : "= " + i.sizeText()
        return "\(i.countText(1)) \(one)"
    }

    /// «Открыл(а)» (v28): после вскрытия срок короче — молоко ~5 дней, консервы 3, сок неделя.
    @ViewBuilder private func openRow(_ g: PantryGroup) -> some View {
        if let o = g.opened {
            let ago = daysBetween(o, Date())
            HStack(spacing: 8) {
                Image(systemName: "lock.open.fill").foregroundStyle(Color.warnOrange)
                Text(ago <= 0 ? L("Opened today") : L("Opened {0} ago", Lp(ago, "day|days")))
                    .font(.subheadline.weight(.semibold))
                Spacer(minLength: 0)
                if let d = FoodDB.openedRule(g.food) {
                    Text(L("keeps ~{0} once open", Lp(d, "day|days"))).font(.caption).foregroundStyle(.secondary)
                }
            }
        } else if g.storage != .freezer, !g.isLeftover, let d = FoodDB.openedDays(g.food, daysLeft: g.daysLeft) {
            Button {
                store.open(g.first.id)
                dismiss() // открытая штука стала своей строкой со своим сроком
            } label: {
                HStack(spacing: 10) {
                    Image(systemName: "lock.open").font(.headline)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(g.qty > 1 ? L("I opened one") : L("I opened it")).font(.subheadline.weight(.bold))
                        Text(L("Once open it keeps ~{0} — I'll shorten the date", Lp(d, "day|days")))
                            .font(.caption).foregroundStyle(.secondary).multilineTextAlignment(.leading)
                    }
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.right").font(.caption.weight(.bold)).foregroundStyle(Color.burgundy.opacity(0.4))
                }
                .foregroundStyle(Color.burgundy)
                .padding(10)
                .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Color.burgundy.opacity(0.07)))
            }
            .buttonStyle(.plain)
        }
    }

    private func tile(_ title: String, _ icon: String) -> some View {
        VStack(spacing: 5) {
            Image(systemName: icon).font(.headline)
            Text(title)
                .font(.caption.weight(.semibold))
                .lineLimit(2)
                .multilineTextAlignment(.center)
                .minimumScaleFactor(0.85)
        }
        .foregroundStyle(Color.burgundy)
        .frame(maxWidth: .infinity, minHeight: 62)
        .padding(.horizontal, 6)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.burgundy.opacity(0.09)))
    }

    private func qtyButton(_ icon: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.headline.weight(.bold))
                .foregroundStyle(Color.burgundy)
                .frame(width: 40, height: 40)
                .background(Circle().fill(Color.burgundy.opacity(0.09)))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(icon == "plus" ? L("One more") : L("One less"))
    }
}

/// Нажатие на плитку действия — лёгкое «вдавливание», как у остальных кнопок.
struct TileButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.94 : 1)
            .animation(.spring(response: 0.3, dampingFraction: 0.5), value: configuration.isPressed)
    }
}
