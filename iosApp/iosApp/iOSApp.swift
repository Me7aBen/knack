import Shared
import SwiftUI

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                // The teacher's QR code carries a knack://live link (CFBundleURLTypes in Info.plist).
                .onOpenURL { url in
                    _ = MainViewController_iosKt.openJoinLink(url: url.absoluteString)
                }
        }
    }
}
