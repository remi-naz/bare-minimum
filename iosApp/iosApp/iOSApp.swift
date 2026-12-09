import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        KoinIosKt.startDependencyInjection()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
