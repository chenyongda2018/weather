import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        KoinHelperKt.startKoinApp()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}