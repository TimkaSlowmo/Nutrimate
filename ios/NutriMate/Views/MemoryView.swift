import SwiftUI

/// «Что я о тебе помню»: всё, чему приложение научилось, — посмотреть и стереть.
struct MemoryView: View {
    @EnvironmentObject var store: AppStore
    @State private var confirm = false

    var body: some View {
        let items = store.habits.summaries()
        List {
            Section {
                Text(L("I learn what you add, eat, cook and throw away — to put your usual things first and suggest better amounts and dishes. It stays on this iPhone."))
                    .font(.subheadline).foregroundStyle(.secondary)
            }
            if items.isEmpty {
                Section { Text(L("Nothing yet.")).foregroundStyle(.secondary) }
            } else {
                Section {
                    ForEach(items) { s in
                        HStack(spacing: 12) {
                            EmojiBadge(emoji: emoji(s.name), name: s.name, size: 40)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(N(s.name)).font(.body.weight(.semibold)).foregroundStyle(Color.burgundy)
                                Text(detail(s)).font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer(minLength: 0)
                            Button { withAnimation { store.forget(s.name) } } label: {
                                Image(systemName: "xmark").font(.subheadline.weight(.bold)).foregroundStyle(Color.burgundy.opacity(0.6))
                                    .frame(width: 36, height: 36)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(L("Forget {0}", N(s.name)))
                        }
                    }
                }
                Section {
                    Button(L("Forget everything"), role: .destructive) { confirm = true }
                }
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.appBackground)
        .contentMargins(.bottom, 100, for: .scrollContent)
        .navigationTitle(L("What I remember"))
        .navigationBarTitleDisplayMode(.inline)
        .alert(L("Forget everything?"), isPresented: $confirm) {
            Button(L("Forget everything"), role: .destructive) { withAnimation { store.forgetAll() } }
            Button(L("Cancel"), role: .cancel) {}
        } message: {
            Text(L("Your fridge and diary stay. Only the habits are erased."))
        }
    }

    private func emoji(_ name: String) -> String {
        FoodDB.shared.byName[name]?.emoji ?? FoodDB.shared.recipeByName[name]?.emoji ?? "🍽️"
    }

    private func detail(_ s: MemorySummary) -> String {
        var parts: [String] = []
        if s.added > 0 { parts.append(L("added {0}", s.added)) }
        if s.eaten > 0 { parts.append(L("eaten {0}", s.eaten)) }
        if s.cooked > 0 { parts.append(L("cooked {0}", s.cooked)) }
        if s.wasted > 0 { parts.append(L("thrown away {0}", s.wasted)) }
        return parts.joined(separator: " · ")
    }
}
