package com.dontsaybojio.reisje.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal actual fun wakeUps(): Flow<Unit> = emptyFlow()
