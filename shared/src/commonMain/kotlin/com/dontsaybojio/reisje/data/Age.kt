package com.dontsaybojio.reisje.data

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Whether this moment is less than [limit] before [now]. A moment still to come means the phone's clock
 * was moved back since: its age is unknown, so it isn't recent. Without that, a cache stamped an hour
 * ahead would count as fresh for an hour.
 */
internal fun Instant.isWithin(limit: Duration, now: Instant): Boolean = this <= now && now - this < limit
