package com.dontsaybojio.reisje.platform

import kotlinx.coroutines.flow.Flow

/**
 * Moments when a timer that is still running may be far behind, or a failed fetch may work again.
 * Web: the tab is looked at again (browsers slow down or stop the timers of a hidden one), or the
 * connection is back. Android and iOS: never.
 */
internal expect fun wakeUps(): Flow<Unit>
