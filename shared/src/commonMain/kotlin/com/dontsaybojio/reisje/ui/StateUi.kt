package com.dontsaybojio.reisje.ui

import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.presentation.CardState
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.state_first_train_tomorrow
import com.dontsaybojio.reisje.resources.state_first_train_tomorrow_at
import com.dontsaybojio.reisje.resources.state_no_more_trains
import com.dontsaybojio.reisje.resources.state_no_trains_body
import com.dontsaybojio.reisje.resources.state_no_trains_title
import com.dontsaybojio.reisje.resources.state_offline_body
import com.dontsaybojio.reisje.resources.state_offline_title
import com.dontsaybojio.reisje.resources.state_server_body
import com.dontsaybojio.reisje.resources.state_server_title
import com.dontsaybojio.reisje.ui.components.HeroAction
import com.dontsaybojio.reisje.ui.components.HeroMessage
import com.dontsaybojio.reisje.ui.components.hhmm
import com.dontsaybojio.reisje.ui.components.rideText
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** The theme colour for a stored favourite colour. */
val FavouriteColorId.ui: FavouriteColor
    get() = when (this) {
        FavouriteColorId.Blue -> FavouriteColor.Blue
        FavouriteColorId.Orange -> FavouriteColor.Orange
        FavouriteColorId.Green -> FavouriteColor.Green
        FavouriteColorId.Ink -> FavouriteColor.Ink
    }

/** The message a card or Route header shows when there's no train to count down to. */
@Composable
fun heroMessage(state: CardState): HeroMessage = when (state) {
    is CardState.NoMoreToday -> HeroMessage(
        title = stringResource(Res.string.state_no_more_trains),
        body = stringResource(Res.string.state_first_train_tomorrow, rideText(state.firstTomorrow.rideMinutes)),
        time = state.firstTomorrow.departure.toLocalDateTime(Amsterdam).time,
    )
    CardState.NoTrains -> HeroMessage(stringResource(Res.string.state_no_trains_title), stringResource(Res.string.state_no_trains_body))
    is CardState.Failed -> when (state.error) {
        FetchError.Offline -> HeroMessage(stringResource(Res.string.state_offline_title), stringResource(Res.string.state_offline_body))
        FetchError.Server -> HeroMessage(stringResource(Res.string.state_server_title), stringResource(Res.string.state_server_body))
    }
    CardState.Loading, is CardState.Trains -> HeroMessage("")
}

/** "Retry" on a card that has no times because the last attempt failed. */
@Composable
fun retryAction(state: CardState, onRetry: () -> Unit): HeroAction? =
    if (state is CardState.Failed) HeroAction(stringResource(Res.string.action_retry), onRetry) else null

/** The quiet line on a saved-route row without a train. */
@Composable
fun statusLine(state: CardState): String? = when (state) {
    is CardState.NoMoreToday -> stringResource(
        Res.string.state_first_train_tomorrow_at,
        state.firstTomorrow.departure.toLocalDateTime(Amsterdam).time.hhmm(),
    )
    CardState.NoTrains -> stringResource(Res.string.state_no_trains_title)
    is CardState.Failed -> stringResource(if (state.error == FetchError.Offline) Res.string.state_offline_title else Res.string.state_server_title)
    CardState.Loading, is CardState.Trains -> null
}
