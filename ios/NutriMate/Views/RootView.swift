import SwiftUI

enum AppTab: Int, CaseIterable, Identifiable {
    case home, fridge, search, recipes, profile
    var id: Int { rawValue }
    var title: String {
        switch self {
        case .home: return L("Home")
        case .fridge: return L("Fridge")
        case .search: return L("Add")
        case .recipes: return L("Recipes")
        case .profile: return L("Profile")
        }
    }
    var icon: String {
        switch self {
        case .home: return "house.fill"
        case .fridge: return "refrigerator.fill"
        case .search: return "plus"
        case .recipes: return "fork.knife"
        case .profile: return "person.crop.circle.fill"
        }
    }
}

struct RootView: View {
    @EnvironmentObject var store: AppStore
    @State private var tab: AppTab = UIShot.enabled ? UIShot.tab : .home
    @State private var shotSheet: ShotSheet? = UIShot.sheet.map { ShotSheet(id: $0) }
    @State private var tutorialStep = 0

    var body: some View {
        ZStack {
            if store.data.profile.registered {
                // смена языка — сразу: экраны пересоздаются с новыми строками
                mainTabs.id(store.data.language).transition(.opacity.combined(with: .scale(scale: 1.03)))
            } else {
                OnboardingView().transition(.opacity)
            }
        }
        .overlay(alignment: .top) {
            if let t = store.toast {
                Text(t)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(Color.burgundy)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(.regularMaterial, in: Capsule())
                    .overlay(Capsule().strokeBorder(Color.paper.opacity(0.9), lineWidth: 1))
                    .shadow(color: .black.opacity(0.12), radius: 10, y: 4)
                    .padding(.top, 6)
                    .transition(.move(edge: .top).combined(with: .opacity))
                    .onTapGesture { withAnimation { store.toast = nil } }
            }
        }
        .sheet(item: $shotSheet) { s in
            switch s.id {
            case "body": BodyView()
            case "chat": ChatView()
            case "eco": EcoImpactView()
            case "shopping": ShoppingView()
            case "week": WeekReportView()
            case "plan": PlanView()
            case "quests": ChallengesView()
            case "quickadd": QuickAddView(initialText: QuickAddDemo.list)
            case "receipt": QuickAddView(demoReceipt: true)
            case "scan": QuickAddView(demoPhoto: UIShot.value("-photo") ?? "bananas")
            case "weekcard": WeekShareSheet()
            case "item": ItemSheet(key: "\(UIShot.value("-item") ?? "Milk")|\(UIShot.value("-place") ?? "fridge")")
            case "addfood": AddFoodSheet(food: FoodDB.shared.byName["Eggs"]!)
            case "cook":
                let db = FoodDB.shared
                if let r = db.recipes.first(where: { $0.name == "Savory Bread Strata" }) ?? db.recipes.first {
                    CookModeView(recipe: r.scaled(to: Int(UIShot.value("-serves") ?? "") ?? r.servings),
                                 startPage: Int(UIShot.value("-cookPage") ?? "2") ?? 2)
                }
            case "recipe":
                let db = FoodDB.shared
                if let r = db.recipes.first(where: { $0.name == "Classic Omelette" }) ?? db.recipes.first {
                    NavigationStack { RecipeDetail(recipe: r, serves: Int(UIShot.value("-serves") ?? "")) }
                }
            default: DiaryView()
            }
        }
        .sheet(item: $store.cookRequest) { r in CookModeView(recipe: r) }
        .sheet(item: $store.newMedal) { m in
            MedalUnlockedView(medal: m)
                .presentationDetents([.medium])
                .presentationBackground(.regularMaterial)
        }
        // даты/числа — в локали выбранного языка
        .environment(\.locale, store.data.language.locale)
    }

    private var mainTabs: some View {
        Group {
            switch tab {
            case .home: HomeView(tab: $tab)
            case .fridge: FridgeView(tab: $tab)
            case .search: SearchView()
            case .recipes: RecipesView()
            case .profile: ProfileView()
            }
        }
        .overlay(alignment: .bottomLeading) {
            if store.data.profile.tutorialDone && store.data.nutrikBuddy {
                NutrikBuddy()
            }
        }
        .overlay(alignment: .bottomTrailing) {
            if let u = store.undo {
                UndoPill(info: u)
                    .padding(.trailing, 14)
                    .padding(.bottom, 10)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .overlay {
            if !store.data.profile.tutorialDone {
                TutorialOverlay(step: $tutorialStep, tab: $tab)
                    .transition(.opacity)
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            GlassTabBar(selection: $tab)
                .padding(.horizontal, 14)
                .padding(.bottom, 2)
        }
    }
}

/// Плашка «Съел: 🥚 Яйца · Отменить» — 6 секунд после действия, свайп вниз или ✕ — скрыть.
struct UndoPill: View {
    let info: UndoInfo
    @EnvironmentObject var store: AppStore

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: info.icon)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(Color.cream)
                .frame(width: 28, height: 28)
                .background(Color.brand, in: Circle())
            Text(info.text)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(Color.burgundy)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Button {
                store.performUndo()
            } label: {
                Text(L("Undo"))
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(Color.cream)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 7)
                    .background(Color.brand, in: Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityHint(L("Brings the product back"))
        }
        .padding(.leading, 6)
        .padding(.trailing, 6)
        .padding(.vertical, 6)
        .background(Color.paper, in: Capsule())
        .overlay(Capsule().strokeBorder(Color.burgundy.opacity(0.12), lineWidth: 1))
        .shadow(color: .black.opacity(0.14), radius: 12, y: 5)
        .frame(maxWidth: 340)
        .frame(maxWidth: .infinity, alignment: .trailing)
        .padding(.leading, 96) // место для Нутрика-помощника слева
        .gesture(DragGesture(minimumDistance: 12).onEnded { v in
            if v.translation.height > 10 || abs(v.translation.width) > 40 { store.dismissUndo() }
        })
    }
}

/// Лист, который открывается сразу при запуске в режиме скриншотов (`-sheet body`).
struct ShotSheet: Identifiable { let id: String }

extension Medal: Equatable {
    static func == (a: Medal, b: Medal) -> Bool { a.id == b.id }
}

struct MedalUnlockedView: View {
    let medal: Medal
    @Environment(\.dismiss) private var dismiss
    @State private var pop = false

    var body: some View {
        VStack(spacing: 14) {
            Text(L("New medal!")).font(.title2.bold()).foregroundStyle(Color.burgundy)
            Text(medal.emoji)
                .font(.system(size: 84))
                .scaleEffect(pop ? 1 : 0.3)
                .rotationEffect(.degrees(pop ? 0 : -25))
            Text(L(medal.title)).font(.title3.bold())
            Text(L(medal.desc)).foregroundStyle(.secondary).multilineTextAlignment(.center)
            Button(L("Yay! 🎉")) { dismiss() }.buttonStyle(PrimaryButtonStyle()).padding(.top, 6)
        }
        .padding(24)
        .onAppear { withAnimation(.spring(response: 0.5, dampingFraction: 0.45)) { pop = true } }
    }
}

/// Стеклянная нижняя панель: 4 вкладки и крупная «＋ Добавить» в центре. Контент прокручивается под стеклом.
struct GlassTabBar: View {
    @Binding var selection: AppTab
    @Namespace private var ns

    var body: some View {
        HStack(spacing: 0) {
            item(.home)
            item(.fridge)
            addButton
            item(.recipes)
            item(.profile)
        }
        .padding(6)
        .background {
            Capsule().fill(.ultraThinMaterial)
                .overlay(Capsule().fill(LinearGradient(colors: [Color.paper.opacity(0.28), Color.appBackground.opacity(0.08)], startPoint: .top, endPoint: .bottom)))
        }
        .overlay(
            Capsule().strokeBorder(LinearGradient(colors: [Color.paper, Color.paper.opacity(0.2), Color.paper.opacity(0.6)], startPoint: .top, endPoint: .bottom), lineWidth: 1)
        )
        .compositingGroup()
        .shadow(color: .black.opacity(0.14), radius: 18, y: 8)
    }

    private func item(_ t: AppTab) -> some View {
        Button { tap(t) } label: {
            VStack(spacing: 3) {
                Image(systemName: t.icon)
                    .font(.system(size: 20, weight: .semibold))
                    .frame(height: 24)
                Text(t.title).font(.system(size: 11, weight: .semibold, design: .rounded))
                    .lineLimit(1).minimumScaleFactor(0.6).allowsTightening(true)
                    .padding(.horizontal, 4) // длинное «Холодильник» не упирается в края капсулы
            }
            .foregroundStyle(selection == t ? Color.burgundy : Color.burgundy.opacity(0.6))
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8)
            .background {
                if selection == t {
                    // «капля» — прозрачная, плавно перетекает между вкладками
                    Capsule()
                        .fill(Color.burgundy.opacity(0.12))
                        .overlay(Capsule().strokeBorder(Color.paper.opacity(0.9), lineWidth: 1))
                        .matchedGeometryEffect(id: "pill", in: ns)
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(t.title)
        .accessibilityAddTraits(selection == t ? .isSelected : [])
    }

    private var addButton: some View {
        Button { tap(.search) } label: {
            VStack(spacing: 2) {
                Image(systemName: "plus")
                    .font(.system(size: 24, weight: .bold))
                    .foregroundStyle(Color.cream)
                    .frame(width: 52, height: 40)
                    .background(Capsule().fill(LinearGradient(colors: [.brandLight, .brand], startPoint: .top, endPoint: .bottom)))
                    .overlay(Capsule().strokeBorder(Color.white.opacity(selection == .search ? 0.7 : 0.25), lineWidth: selection == .search ? 2 : 1))
                Text(AppTab.search.title).font(.system(size: 11, weight: .bold, design: .rounded))
                    .foregroundStyle(Color.burgundy)
                    .lineLimit(1).minimumScaleFactor(0.6)
            }
            .frame(maxWidth: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(TileButtonStyle())
        .accessibilityLabel(AppTab.search.title)
    }

    private func tap(_ t: AppTab) {
        guard t != selection else { return }
        UIImpactFeedbackGenerator(style: .soft).impactOccurred()
        withAnimation(.spring(response: 0.32, dampingFraction: 0.86)) { selection = t }
    }
}
