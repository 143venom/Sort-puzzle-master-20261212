package com.example.ads

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Handles Google Play / AdMob GDPR & regional privacy consent via
 * Google User Messaging Platform (UMP) SDK.
 */
class ConsentManager {
    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val mobileAdsInitCalled = AtomicBoolean(false)

    fun gatherConsent(activity: Activity, onCanRequestAds: () -> Unit) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        _canRequestAds.value = consentInfo.canRequestAds()
        _isPrivacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        if (consentInfo.canRequestAds() && mobileAdsInitCalled.compareAndSet(false, true)) {
            onCanRequestAds()
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "UMP consent form warning: ${formError.errorCode} - ${formError.message}")
                    }
                    _isPrivacyOptionsRequired.value =
                        consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    val allowed = consentInfo.canRequestAds()
                    _canRequestAds.value = allowed
                    if (allowed && mobileAdsInitCalled.compareAndSet(false, true)) {
                        onCanRequestAds()
                    }
                }
            },
            { requestError ->
                Log.w(TAG, "UMP info update fallback: ${requestError.errorCode} - ${requestError.message}")
                val allowed = consentInfo.canRequestAds()
                _canRequestAds.value = allowed
                // Allow non-personalized/standard ad init on offline/timeout fallback if consent status permits
                if (allowed && mobileAdsInitCalled.compareAndSet(false, true)) {
                    onCanRequestAds()
                }
            }
        )
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Log.w(TAG, "Privacy options form error: ${formError.message}")
            }
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            _isPrivacyOptionsRequired.value =
                consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            _canRequestAds.value = consentInfo.canRequestAds()
            onDismissed()
        }
    }

    companion object {
        private const val TAG = "ConsentManager"
    }
}
