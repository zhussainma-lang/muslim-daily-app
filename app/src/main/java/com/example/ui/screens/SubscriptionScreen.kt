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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
            if (subscriptionStatus.activePlan == SubscriptionPlan.MONTHLY_19) SubscriptionPlan.MONTHLY_19
            else SubscriptionPlan.YEARLY_199
        )
    }
    var selectedPaymentOption by remember(subscriptionStatus.selectedPaymentOption) {
        mutableStateOf(subscriptionStatus.selectedPaymentOption)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isPaywallLocked) {
                            "3-Day Free Trial Ended"
                        } else {
                            stringResource(R.string.subscription_title)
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
                                        isPaywallLocked -> "3-Day Free Trial Completed • Payment Required"
                                        subscriptionStatus.isSubscriptionPaid -> "Paid Pro Membership Active"
                                        subscriptionStatus.isInFreeTrial ->
                                            "3-Day Free Trial • ${subscriptionStatus.trialDaysRemaining} Day(s) Remaining"
                                        else -> stringResource(R.string.subscription_trial_badge)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPaywallLocked) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                        }

                        Text(
                            text = if (isPaywallLocked) "Continue Muslim Daily Pro" else "Muslim Daily Pro",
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
                            text = if (isPaywallLocked) {
                                "Your account's 3-day free login trial has finished. Choose Monthly (₹19/month) or Yearly (₹199/year) and select a payment option to unlock full access."
                            } else {
                                "Your login gives you 3 full days free across Prayer Times, Ramadan Companion, Suhoor Alarm, Qibla, Quran & AI Studio. Afterwards choose ₹19/month or ₹199/year."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (subscriptionStatus.isSubscriptionPaid) {
                            Surface(
                                color = AlignedEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AlignedEmerald)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Active: ${subscriptionStatus.activePlan.title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AlignedEmerald
                                        )
                                        Text(
                                            text = "Payment: ${subscriptionStatus.selectedPaymentOption.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(onClick = onCancelPreview) {
                                        Text("End Paid Preview")
                                    }
                                }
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
                    plan = SubscriptionPlan.MONTHLY_19,
                    badgeText = if (isPaywallLocked) "Monthly Charge" else "After 3 Days Free",
                    isSelected = selectedPlan == SubscriptionPlan.MONTHLY_19,
                    isCurrentActive = subscriptionStatus.isSubscriptionPaid &&
                        subscriptionStatus.activePlan == SubscriptionPlan.MONTHLY_19,
                    onClick = { selectedPlan = SubscriptionPlan.MONTHLY_19 },
                    modifier = Modifier.testTag("plan_monthly_19")
                )
            }

            item {
                PlanOptionCard(
                    plan = SubscriptionPlan.YEARLY_199,
                    badgeText = "Best Value • Save ₹29/yr",
                    isSelected = selectedPlan == SubscriptionPlan.YEARLY_199,
                    isCurrentActive = subscriptionStatus.isSubscriptionPaid &&
                        subscriptionStatus.activePlan == SubscriptionPlan.YEARLY_199,
                    onClick = { selectedPlan = SubscriptionPlan.YEARLY_199 },
                    modifier = Modifier.testTag("plan_yearly_199")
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
                    val isAlreadyThisPaidPlan = subscriptionStatus.isSubscriptionPaid &&
                        subscriptionStatus.activePlan == selectedPlan
                    Button(
                        onClick = { onSubscribe(activity, selectedPlan, selectedPaymentOption) },
                        enabled = !isAlreadyThisPaidPlan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_free_trial_button")
                    ) {
                        val unit = if (selectedPlan == SubscriptionPlan.MONTHLY_19) "mo" else "yr"
                        Text(
                            text = when {
                                isAlreadyThisPaidPlan ->
                                    "Active Plan (${selectedPlan.priceLabel}/$unit)"
                                isPaywallLocked ->
                                    "Pay ${selectedPlan.priceLabel}/$unit via ${selectedPaymentOption.title.substringBefore(" ")}"
                                else ->
                                    "Subscribe Now • ${selectedPlan.priceLabel}/$unit (${selectedPaymentOption.title.substringBefore(" ")})"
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

                    val billingNote = if (billingState.isPlayStoreReady && billingState.productsById.isNotEmpty()) {
                        "Billed securely via Google Play (${selectedPaymentOption.title})."
                    } else {
                        "Google Play Billing configured (Monthly ₹19 / Yearly ₹199 • ${selectedPaymentOption.title}). Confirming updates your cloud subscription status when Play Console SKUs are in sandbox preview."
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
