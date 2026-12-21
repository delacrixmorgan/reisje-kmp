import Shared
import UIKit

/// Hosts the shared Compose UI full screen; Compose handles safe areas itself.
final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession, options connectionOptions: UIScene.ConnectionOptions) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let proxyBaseUrl = Bundle.main.object(forInfoDictionaryKey: "ReisjeProxyBaseURL") as? String ?? ""
        #if DEBUG
        let isDebugBuild = true
        #else
        let isDebugBuild = false
        #endif
        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = MainViewControllerKt.MainViewController(
            proxyBaseUrl: proxyBaseUrl,
            isDebugBuild: isDebugBuild,
            widgetBridge: IOSWidgetBridge()
        )
        window.makeKeyAndVisible()
        self.window = window
        // Launched by a widget tap: reisje://route/<favourite id>.
        if let url = connectionOptions.urlContexts.first?.url { _ = DeepLinks.shared.open(url: url.absoluteString) }
    }

    /// A widget tapped while the app is running.
    func scene(_ scene: UIScene, openURLContexts URLContexts: Set<UIOpenURLContext>) {
        if let url = URLContexts.first?.url { _ = DeepLinks.shared.open(url: url.absoluteString) }
    }
}
