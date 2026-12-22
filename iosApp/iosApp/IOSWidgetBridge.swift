import Foundation
import Shared
import WidgetKit

/// The shared code writes the widget snapshot into the App Group itself (`WidgetSync`); this reloads
/// the widget timelines after each change. A foreground app's reloads don't count against WidgetKit's
/// budget. iOS can't add a widget for the user, so pinning is off: Add a widget shows the steps.
final class IOSWidgetBridge: NSObject, WidgetBridge {
    func reloadWidgets() {
        WidgetCenter.shared.reloadAllTimelines()
    }

    var canPinWidgets: Bool { false }

    func requestPinWidget(favouriteId: String, size: WidgetSize) -> Bool { false }

    /// iOS can't do this for the user either. The new, empty snapshot makes them say "No routes yet".
    func removeWidgets() {}
}
