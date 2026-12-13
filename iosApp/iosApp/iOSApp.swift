import SwiftUI
import UIKit
import ComposeApp

/** Lets the shared app decide the allowed orientations (portrait, except the piano). */
class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication, supportedInterfaceOrientationsFor window: UIWindow?) -> UIInterfaceOrientationMask {
        UIInterfaceOrientationMask(rawValue: UInt(Platform_iosKt.supportedOrientationMask()))
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    init() {
        MidiInput.shared.start()   // a MIDI keyboard plays the on-screen keys
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
