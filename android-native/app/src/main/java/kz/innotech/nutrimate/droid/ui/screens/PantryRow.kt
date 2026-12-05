package kz.innotech.nutrimate.droid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.PantryGroup
import kz.innotech.nutrimate.droid.data.UnitKind
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.FreshBar
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.semibold

/** Строка продукта: иконка, название, количество, статус, полоска свежести. */
@Composable
fun PantryRow(item: PantryGroup, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EmojiBadge(item.emoji, item.name)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // название и количество слева, значок места — у правого края (Spacer() в iOS)
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(N(item.name), style = T.body.semibold().color(NM.burgundy), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    val unit = item.packInfo.unit
                    if (item.qty > 1 || (unit != UnitKind.PIECE && unit != UnitKind.BUNCH)) {
                        Box(Modifier.background(NM.brand, Capsule).padding(horizontal = 7.dp, vertical = 1.dp)) {
                            Text(item.amountText, style = T.caption.bold().color(NM.cream).copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
                        }
                    }
                }
                Text(item.storage.emoji, style = T.caption)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.status, style = T.caption.semibold().color(NM.freshness(item.daysLeft)), maxLines = 1)
                val extra = listOfNotNull(
                    if (item.isLeftover) L("· 🥡 leftovers") else null,
                    if (item.opened != null) L("· 🔓 opened") else null,
                    if (item.batches.size > 1) "· " + Lp(item.batches.size, "batch|batches") else null,
                )
                for (e in extra) Text(e, style = T.caption.color(NM.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FreshBar(item.fresh, NM.freshness(item.daysLeft))
        }
    }
}
