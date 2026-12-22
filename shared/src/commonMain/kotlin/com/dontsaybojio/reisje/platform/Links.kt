package com.dontsaybojio.reisje.platform

/** Opens addresses outside the app: web pages, a new email, the store. */
fun interface LinkOpener {
    /** [onFailed] is called when nothing on the phone or in the browser can open [url] (no email app, say). */
    fun open(url: String, onFailed: () -> Unit)
}

/** For tests, previews and hosts without a way out. */
object NoLinks : LinkOpener {
    override fun open(url: String, onFailed: () -> Unit) = onFailed()
}

/** The app's version as the stores know it: "1.0.0" and build "1". */
data class AppVersion(val name: String, val build: String)

/** Every address Settings links to. */
object AppLinks {
    const val DEVELOPER = "https://github.com/delacrixmorgan"
    const val SOURCE_CODE = "https://github.com/delacrixmorgan/reisje-kmp"

    /** The file on the main branch, so a change to the policy needs no app update. */
    const val PRIVACY_POLICY = "$SOURCE_CODE/blob/main/PRIVACY.md"
    const val NS_API_PORTAL = "https://apiportal.ns.nl"

    const val FEEDBACK_EMAIL = "reisje@dontsaybojio.com"
    const val FEEDBACK_SUBJECT = "Reisje - App Feedback"
    val feedback: String = "mailto:$FEEDBACK_EMAIL?subject=${FEEDBACK_SUBJECT.replace(" ", "%20")}"

    private const val ANDROID_APP_ID = "com.dontsaybojio.reisje.android"

    /** The number App Store Connect gives the app ("id…" in its store address). Null until the app has one. */
    private val APP_STORE_ID: String? = null

    /**
     * The store page for a rating, best first: Google Play's app, then its website. Empty if the app has no
     * page yet, and on the web, which has no store.
     */
    fun rate(platform: Platform, appStoreId: String? = APP_STORE_ID): List<String> = when {
        platform == Platform.Android -> listOf("market://details?id=$ANDROID_APP_ID", "https://play.google.com/store/apps/details?id=$ANDROID_APP_ID")
        platform == Platform.Ios && appStoreId != null -> listOf("https://apps.apple.com/app/id$appStoreId?action=write-review")
        else -> emptyList()
    }
}

/** Opens the first of [urls] that works; [onFailed] when none does. */
fun LinkOpener.openFirst(urls: List<String>, onFailed: () -> Unit) {
    val url = urls.firstOrNull() ?: return onFailed()
    open(url) { openFirst(urls.drop(1), onFailed) }
}
