package com.dontsaybojio.reisje

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * The window's root: hosts the Compose UI as a child and owns the status bar style, which Compose
 * sets per screen through `StatusBarIcons` (light icons over Route's coloured header). Compose
 * Multiplatform deprecated its own status-bar delegate in favour of a parent view controller like this.
 */
@OptIn(ExperimentalForeignApi::class)
class ReisjeRootViewController(private val content: UIViewController) : UIViewController(nibName = null, bundle = null) {

    var lightStatusBar: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            setNeedsStatusBarAppearanceUpdate()
        }

    override fun preferredStatusBarStyle(): UIStatusBarStyle =
        if (lightStatusBar) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent

    override fun viewDidLoad() {
        super.viewDidLoad()
        addChildViewController(content)
        content.view.setFrame(view.bounds)
        content.view.setAutoresizingMask(UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight)
        view.addSubview(content.view)
        content.didMoveToParentViewController(this)
        RootViewControllers.current = this
    }
}

/** The one root in the app's single window. (A companion of an Objective-C subclass can't hold state.) */
internal object RootViewControllers {
    var current: ReisjeRootViewController? = null
}
