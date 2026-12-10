package com.j4x.flowta.core.presentation.theme

import androidx.compose.ui.graphics.Color

// Brand
val Indigo500   = Color(0xFF3F51B5)
val Indigo700   = Color(0xFF303F9F)
val Indigo200   = Color(0xFF9FA8DA)

// Semantic
// Text tokens (on surfaces, >= 4.5:1), fill tokens (bars/dots, >= 3:1), solid tokens (filled tab with onSolid label)
val IncomeTextLight  = Color(0xFF1F7A4C); val IncomeFillLight  = Color(0xFF3A9564); val IncomeSolidLight = Color(0xFF1F7A4C)
val ExpenseTextLight = Color(0xFFC0392B); val ExpenseFillLight = Color(0xFFD9534F); val ExpenseSolidLight = Color(0xFFC0392B)
val IncomeTextDark   = Color(0xFF6FCF97); val IncomeFillDark   = Color(0xFF4CAF7A); val IncomeSolidDark  = Color(0xFF4CAF7A)
val ExpenseTextDark  = Color(0xFFFF8A80); val ExpenseFillDark  = Color(0xFFE8665C); val ExpenseSolidDark = Color(0xFFE8665C)
val OnSolidLight = Color(0xFFFFFFFF)
val OnSolidDark  = Color(0xFF121212)

// Transaction bubbles: soft tinted container + strong same-hue text (all >= 4.5:1)
val IncomeBubbleLight   = Color(0xFFE3F5EA); val IncomeBubbleTextLight   = Color(0xFF14632F); val IncomeBubbleDateLight   = Color(0xFF2E6B45)
val ExpenseBubbleLight  = Color(0xFFFCE8E6); val ExpenseBubbleTextLight  = Color(0xFFA3261B); val ExpenseBubbleDateLight  = Color(0xFF8A3A33)
val TransferBubbleLight = Color(0xFFE8EAF6); val TransferBubbleTextLight = Color(0xFF283593); val TransferBubbleDateLight = Color(0xFF3F4A8F)
val IncomeBubbleDark    = Color(0xFF16301F); val IncomeBubbleTextDark    = Color(0xFF7EE2A3); val IncomeBubbleDateDark    = Color(0xFF8FCFA8)
val ExpenseBubbleDark   = Color(0xFF3A1A18); val ExpenseBubbleTextDark   = Color(0xFFFF9A8F); val ExpenseBubbleDateDark   = Color(0xFFE8A9A2)
val TransferBubbleDark  = Color(0xFF1E2240); val TransferBubbleTextDark  = Color(0xFFAAB4F5); val TransferBubbleDateDark  = Color(0xFFA3ACE0)

// Surfaces — dark (MiCuadre night palette: green-tinted near-black)
val DarkBackground = Color(0xFF0B0F0E)
val DarkSurface    = Color(0xFF151B19)
val DarkSurface2   = Color(0xFF1D2522)
val DarkOutline        = Color(0xFF2A3430)
val DarkOutlineVariant = Color(0xFF222B28)
val DarkOnSurface        = Color(0xFFF2F5F3)
val DarkOnSurfaceVariant = Color(0xFF9AA8A2)

// Accents — dark (MiCuadre): mint primary, gold tertiary
val Mint500          = Color(0xFF3DDC97)
val OnMint           = Color(0xFF04140D)
val MintContainer    = Color(0xFF12291F)
val OnMintContainer  = Color(0xFF7BEBB8)
val Gold200          = Color(0xFFE8C27A)
val GoldContainer    = Color(0xFF2E2614)
val OnGoldContainer  = Color(0xFFF0D29A)

// Surfaces — light
val LightBackground = Color(0xFFF5F5F5)
val LightSurface    = Color(0xFFFFFFFF)
val LightSurface2   = Color(0xFFF0F0F0)

// Goal deposits/withdrawals (teal), centered like transfers.
val GoalBubbleLight = Color(0xFFE0F2F1); val GoalBubbleTextLight = Color(0xFF00695C); val GoalBubbleDateLight = Color(0xFF2E6B63)
val GoalBubbleDark  = Color(0xFF12302D); val GoalBubbleTextDark  = Color(0xFF80CBC4); val GoalBubbleDateDark  = Color(0xFF8FC2BC)
