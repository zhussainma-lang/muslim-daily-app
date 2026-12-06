package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.PlayBillingState
import com.example.domain.model.PaymentOption
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.MonoClockFamily
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    subscriptionStatus: SubscriptionStatus,
    billingState: PlayBillingState,
    isPaywallLocked: Boolean = false,
    userEmail: String? = null,
    actionErrorMessage: String? = null,
    onBack: () -> Unit,
    onSubscribe: (Activity?, SubscriptionPlan, PaymentOption) -> Unit,
    onPaymentOptionSelected: (PaymentOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onCancelPreview: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedPlan by remember(subscriptionStatus.activePlan) {
        mutableStateOf(
            if (subscriptionStatus.activePlan == SubscriptionPlan.MONTHLY_29) SubscriptionPlan.MONTHLY_29
            else SubscriptionPlan.YEARLY_299
        )
    }
    var selectedPaymentOption by remember(subscriptionStatus.selectedPaymentOption) {
        mutableStateOf(subscriptionStatus.selectedPaymentOption)
    }
    val expiryDateLabel = remember(subscriptionStatus.paidExpiresAtMillis) {
        if (subscriptionStatus.paidExpiresAtMillis > 0L) {
            Instant.ofEpochMilli(subscriptionStatus.paidExpiresAtMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        } else null
    }
    val hasPlaySkuReady = billingState.isPlayStoreReady && billingState.productsById.isNotEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            isPaywallLocked && subscriptionStatus.isPaidExpired -> "Plan Expired • Payment Mode"
                            isPaywallLocked -> "Free Days Ended • Payment Mode"
                            else -> stringResource(R.string.subscription_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
                    )
                },
                navigationIcon = {
                    if (!isPaywallLocked) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("subscription_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("subscription_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign Out")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(
                        1.dp,
                        if (isPaywallLocked) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_muslim_daily_emblem),
                            contentDescription = "Muslim Daily Emblem",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )

                        Surface(
                            color = if (isPaywallLocked) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPaywallLocked) Icons.Filled.Lock else Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (isPaywallLocked) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isPaywallLocked && subscriptionStatus.isPaidExpired ->
                                            "Subscription Ended • Recharge Required"
                                        isPaywallLocked ->
                                            "3-Day Free Trial Completed • Payment Mode"
                                        subscriptionStatus.isRechargeReminderDue ->
                                            "Recharge Soon • ${subscriptionStatus.paidDaysRemaining} Day(s) Remaining"
                                        subscriptionStatus.hasActivePaidSubscription ->
                                            "Active Plan • ${subscriptionStatus.paidDaysRemaining} Day(s) Remaining"
                                        subscriptionStatus.isInFreeTrial ->
                                            "3-Day Free Trial • ${subscriptionStatus.trialDaysRemaining} Day(s) Remaining"
                                        subscriptionStatus.isFreeContinuationAfterTrial ->
                                            "Trial Ended • Free Access Continues"
                                        else -> stringResource(R.string.subscription_trial_badge)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPaywallLocked || subscriptionStatus.isRechargeReminderDue) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                        }

                        Text(
                            text = if (isPaywallLocked) "Payment Mode • Muslim Daily Pro" else "Muslim Daily Pro",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayCinzelFamily)
                        )

                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = "Signed in as $userEmail",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = when {
                                isPaywallLocked && subscriptionStatus.isPaidExpired ->
                                    "Your paid days have ended. Recharge Monthly (₹29 / 30 days) or Yearly (₹299 / 365 days) to unlock access and track remaining days."
                                isPaywallLocked ->
                                    "Your 3-day free trial has ended and the app is now in Payment Mode. Select Monthly (₹29 / 30 days) or Yearly (₹299 / 365 days) below."
                                subscriptionStatus.isFreeContinuationAfterTrial ->
                                    "Your 3-day login trial is complete, and your free access continues while in pre-production. When production starts, Monthly (₹29 / 30 days) or Yearly (₹299 / 365 days) plans apply."
                                else ->
                                    "First 3 days free on login (and free access continues after 3 days until production payment launch). Monthly is ₹29/mo and Yearly is ₹299/yr."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (subscriptionStatus.hasActivePaidSubscription) {
                            val totalDays = subscriptionStatus.activePlan.durationDays.coerceAtLeast(1)
                            val progress = (subscriptionStatus.paidDaysRemaining.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
                            val isWarning = subscriptionStatus.isRechargeReminderDue
                            Surface(
                                color = if (isWarning) {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                } else {
                                    AlignedEmerald.copy(alpha = 0.14f)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isWarning) MaterialTheme.colorScheme.error else AlignedEmerald
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${subscriptionStatus.activePlan.title} • ${subscriptionStatus.paidDaysRemaining} Day(s) Left",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isWarning) MaterialTheme.colorScheme.error else AlignedEmerald
                                            )
                                            Text(
                                                text = (expiryDateLabel?.let { "Valid until $it • " } ?: "") +
                                                    subscriptionStatus.selectedPaymentOption.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = onCancelPreview) {
                                            Text("End Preview")
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        strokeCap = StrokeCap.Round,
                                        color = if (isWarning) MaterialTheme.colorScheme.error else AlignedEmerald,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                    )
                                    if (isWarning) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Ending within 7 days! Please recharge below before expiry.",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!hasPlaySkuReady) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_link_pending_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Payment Link Pending Production",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Live payment gateway links are not added yet and will be connected after production release. Free app access continues after the 3-day trial until production, or you can preview ₹29/₹299 plans below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (!actionErrorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = actionErrorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Choose Your Plan",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
                )
            }

            item {
                PlanOptionCard(
                    plan = SubscriptionPlan.MONTHLY_29,
                    badgeText = if (isPaywallLocked) "Monthly Charge" else "30 Days • ₹29",
                    isSelected = selectedPlan == SubscriptionPlan.MONTHLY_29,
                    isCurrentActive = subscriptionStatus.isSubscriptionPaid &&
                        subscriptionStatus.activePlan == SubscriptionPlan.MONTHLY_29,
                    onClick = { selectedPlan = SubscriptionPlan.MONTHLY_29 },
                    modifier = Modifier.testTag("plan_monthly_29")
                )
            }

            item {
                PlanOptionCard(
                    plan = SubscriptionPlan.YEARLY_299,
                    badgeText = "Best Value • Save ₹49/yr",
                    isSelected = selectedPlan == SubscriptionPlan.YEARLY_299,
                    isCurrentActive = subscriptionStatus.isSubscriptionPaid &&
                        subscriptionStatus.activePlan == SubscriptionPlan.YEARLY_299,
                    onClick = { selectedPlan = SubscriptionPlan.YEARLY_299 },
                    modifier = Modifier.testTag("plan_yearly_299")
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Payment Option (After 3-Day Free Trial)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isPaywallLocked) {
                                "Select how to pay ${selectedPlan.priceLabel} ${selectedPlan.billingCycle} via Google Play:"
                            } else {
                                "Choose your preferred payment method for billing after Day 3:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        PaymentOption.entries.forEach { option ->
                            val selected = selectedPaymentOption == option
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPaymentOption = option
                                        onPaymentOptionSelected(option)
                                    }
                                    .testTag("payment_option_${option.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            selectedPaymentOption = option
                                            onPaymentOptionSelected(option)
                                        }
                                    )
                                    Icon(
                                        imageVector = when (option) {
                                            PaymentOption.UPI -> Icons.Filled.QrCode2
                                            PaymentOption.CARD -> Icons.Filled.CreditCard
                                            PaymentOption.NETBANKING_PLAY -> Icons.Filled.AccountBalance
                                        },
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = option.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Included in Muslim Daily Pro",
                            style = MaterialTheme.typography.titleMedium
                        )
                        listOf(
                            "Login-based 3-day free trial tracked per account",
                            "Islamic Art & Greeting Card Studio (Nano Banana 2.1)",
                            "Serene Soundscape Generator (Lyria 30s & Full Tracks)",
                            "Ramadan Suhoor Alarm, 30-day Fast Tracker & Custom Adhan Alerts"
                        ).forEach { benefit ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(text = benefit, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isAlreadyActiveAndNotExpiring = subscriptionStatus.hasActivePaidSubscription &&
                        subscriptionStatus.activePlan == selectedPlan &&
                        !subscriptionStatus.isRechargeReminderDue
                    Button(
                        onClick = { onSubscribe(activity, selectedPlan, selectedPaymentOption) },
                        enabled = !isAlreadyActiveAndNotExpiring,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_free_trial_button")
                    ) {
                        val unit = if (selectedPlan == SubscriptionPlan.MONTHLY_29) "mo" else "yr"
                        Text(
                            text = when {
                                isAlreadyActiveAndNotExpiring ->
                                    "Active (${subscriptionStatus.paidDaysRemaining} Day(s) Remaining)"
                                hasPlaySkuReady && subscriptionStatus.isRechargeReminderDue ->
                                    "Recharge ${selectedPlan.priceLabel}/$unit (+${selectedPlan.durationDays} Days)"
                                hasPlaySkuReady ->
                                    "Pay ${selectedPlan.priceLabel}/$unit via ${selectedPaymentOption.title.substringBefore(" ")}"
                                subscriptionStatus.isRechargeReminderDue ->
                                    "Recharge Preview • +${selectedPlan.durationDays} Days (${selectedPlan.priceLabel})"
                                else ->
                                    "Activate Preview • ${selectedPlan.priceLabel}/$unit (${selectedPlan.durationDays} Days)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_purchases_button")
                    ) {
                        Text("Restore Google Play Purchases")
                    }

                    val billingNote = if (hasPlaySkuReady) {
                        "Billed securely via Google Play (${selectedPaymentOption.title})."
                    } else {
                        "Pre-production mode: No live payment link is attached yet (will be added after production). Activating preview records ${selectedPlan.durationDays} days and enables the 7-day recharge reminder."
                    }
                    Text(
                        text = billingNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: SubscriptionPlan,
    badgeText: String,
    isSelected: Boolean,
    isCurrentActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = plan.trialNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isCurrentActive) {
                    Text(
                        text = "Currently Active",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlignedEmerald
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = plan.priceLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = MonoClockFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = plan.billingCycle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
