package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

enum class MainTab(val route: String) {
  HOME("home"),
  TRANSACTIONS("transactions"),
  IMPORT_SMS("import_sms"),
  ACCOUNT("account"),
}

@Composable
fun LedgerlyBottomNavBar(
  currentTab: MainTab,
  pendingSmsCount: Int,
  onSelectTab: (MainTab) -> Unit,
  onAddTransactionClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.BottomCenter,
  ) {
    // Background bar surface (kept as a sibling so it never clips the elevated FAB)
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      shadowElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding(),
      ) {
        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        )
        Box(modifier = Modifier.height(68.dp))
      }
    }

    // Foreground tab items + elevated central FAB inside unclipped overhang container
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(top = 20.dp),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Row(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .height(68.dp)
          .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NavBarTabItem(
          label = stringResource(R.string.nav_home),
          selected = currentTab == MainTab.HOME,
          selectedIcon = Icons.Filled.Home,
          unselectedIcon = Icons.Outlined.Home,
          onClick = { onSelectTab(MainTab.HOME) },
          modifier = Modifier
            .weight(1f)
            .testTag("nav_home_tab"),
        )

        NavBarTabItem(
          label = stringResource(R.string.nav_transactions),
          selected = currentTab == MainTab.TRANSACTIONS,
          selectedIcon = Icons.Filled.ReceiptLong,
          unselectedIcon = Icons.Outlined.ReceiptLong,
          onClick = { onSelectTab(MainTab.TRANSACTIONS) },
          modifier = Modifier
            .weight(1f)
            .testTag("nav_transactions_tab"),
        )

        // Central Floating Action Button (+)
        Box(
          modifier = Modifier.weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .offset(y = (-18).dp)
              .size(52.dp)
              .shadow(elevation = 8.dp, shape = CircleShape)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onAddTransactionClick,
              )
              .testTag("fab_add_transaction"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = stringResource(R.string.cd_add_manual_transaction),
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        NavBarTabItem(
          label = stringResource(R.string.nav_import_sms),
          selected = currentTab == MainTab.IMPORT_SMS,
          selectedIcon = Icons.Filled.Sms,
          unselectedIcon = Icons.Outlined.Sms,
          badgeCount = pendingSmsCount,
          onClick = { onSelectTab(MainTab.IMPORT_SMS) },
          modifier = Modifier
            .weight(1f)
            .testTag("nav_import_sms_tab"),
        )

        NavBarTabItem(
          label = stringResource(R.string.nav_account),
          selected = currentTab == MainTab.ACCOUNT,
          selectedIcon = Icons.Filled.Person,
          unselectedIcon = Icons.Outlined.Person,
          onClick = { onSelectTab(MainTab.ACCOUNT) },
          modifier = Modifier
            .weight(1f)
            .testTag("nav_account_tab"),
        )
      }
    }
  }
}

@Composable
private fun NavBarTabItem(
  label: String,
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
) {
  val contentColor = if (selected) {
    MaterialTheme.colorScheme.onSurface
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }

  Column(
    modifier = modifier
      .height(56.dp)
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(contentAlignment = Alignment.TopEnd) {
      Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(24.dp),
      )
      if (badgeCount > 0) {
        Badge(
          modifier = Modifier.offset(x = 8.dp, y = (-4).dp),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Text(
            text = badgeCount.toString(),
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
