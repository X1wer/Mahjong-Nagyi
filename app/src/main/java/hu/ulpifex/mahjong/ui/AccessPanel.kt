package hu.ulpifex.mahjong.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ulpifex.mahjong.R

/**
 * The panel at a locked level: the yes/no question about a Sétapont point, or why no new level can open now.
 * Only its buttons close it (and the phone's Back), so a stray tap beside it changes nothing.
 */
@Composable
fun AccessPanel(vm: AppViewModel, dialog: AccessDialog) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Scrim {
        Panel {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = p.text, modifier = Modifier.size(48.dp))
            if (dialog is AccessDialog.Ask) {
                Text(
                    stringResource(R.string.access_ask_title),
                    color = p.text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                accessText(dialog),
                color = p.text,
                fontSize = 25.sp,
                lineHeight = 32.sp,
                textAlign = TextAlign.Center,
                // TalkBack reads it out as soon as the panel appears.
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            when (dialog) {
                is AccessDialog.Ask -> {
                    BigButton(
                        stringResource(if (vm.buying) R.string.access_wait else R.string.access_yes),
                        vm::buyLevels,
                        icon = Icons.Filled.Check,
                        minHeight = 96.dp,
                    )
                    BigButton(stringResource(R.string.access_no), vm::dismissAccess, primary = false, icon = Icons.Filled.Close)
                }
                is AccessDialog.NotEnough -> {
                    val intent = vm.setapontIntent()
                    if (intent != null) {
                        BigButton(stringResource(R.string.access_open_setapont), {
                            vm.dismissAccess()
                            context.startActivity(intent)
                        })
                    }
                    BigButton(stringResource(R.string.access_ok), vm::dismissAccess, primary = intent == null)
                }
                else -> BigButton(stringResource(R.string.access_ok), vm::dismissAccess)
            }
        }
    }
}

@Composable
private fun accessText(dialog: AccessDialog): String = when (dialog) {
    is AccessDialog.Ask -> pluralStringResource(
        R.plurals.access_ask, dialog.balance, dialog.last - dialog.first + 1, dialog.first, dialog.last, dialog.balance,
    )
    is AccessDialog.OpenFirst -> stringResource(R.string.access_open_first, dialog.next)
    AccessDialog.NoSetapont -> stringResource(R.string.access_no_setapont)
    is AccessDialog.NotEnough -> dialog.stepsToNextPoint?.let { steps ->
        pluralStringResource(R.plurals.access_not_enough_steps, steps, steps)
    } ?: stringResource(R.string.access_not_enough)
    AccessDialog.NotAvailable -> stringResource(R.string.access_not_available)
    AccessDialog.TryLater -> stringResource(R.string.access_try_later)
    AccessDialog.PendingTryLater -> stringResource(R.string.access_pending)
}
