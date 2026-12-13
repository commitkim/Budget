import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        PlatformModule_iosKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
