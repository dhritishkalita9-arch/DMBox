package com.dmonly.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class RulesPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _firewallEnabled = MutableStateFlow(prefs.getBoolean(KEY_FIREWALL_ENABLED, true))
    val firewallEnabled: StateFlow<Boolean> = _firewallEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _githubRepo = MutableStateFlow(
        prefs.getString(KEY_GITHUB_REPO, null)?.takeIf { it.isNotBlank() }
            ?: com.dmonly.app.engine.AppUpdater.DEFAULT_REPO_SLUG
    )
    val githubRepo: StateFlow<String> = _githubRepo.asStateFlow()

    private val _onboardingComplete =
        MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false))
    val onboardingComplete: StateFlow<Boolean> = _onboardingComplete.asStateFlow()

    private val _igSilencedConfirmed =
        MutableStateFlow(prefs.getBoolean(KEY_IG_SILENCED_CONFIRMED, false))
    val igSilencedConfirmed: StateFlow<Boolean> = _igSilencedConfirmed.asStateFlow()

    private val _igChannelObservedLoud =
        MutableStateFlow(prefs.getBoolean(KEY_IG_CHANNEL_LOUD, false))
    val igChannelObservedLoud: StateFlow<Boolean> = _igChannelObservedLoud.asStateFlow()

    private val _igChannelObservedSilent =
        MutableStateFlow(prefs.getBoolean(KEY_IG_CHANNEL_SILENT, false))
    val igChannelObservedSilent: StateFlow<Boolean> = _igChannelObservedSilent.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _rules = MutableStateFlow(loadRules())
    val rules: StateFlow<FilterRules> = _rules.asStateFlow()

    fun setFirewallEnabled(enabled: Boolean) {
        if (_firewallEnabled.value == enabled) return
        prefs.edit().putBoolean(KEY_FIREWALL_ENABLED, enabled).apply()
        _firewallEnabled.value = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        if (_hapticsEnabled.value == enabled) return
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    fun setGithubRepo(slug: String) {
        if (_githubRepo.value == slug) return
        prefs.edit().putString(KEY_GITHUB_REPO, slug).apply()
        _githubRepo.value = slug
    }

    fun setOnboardingComplete(complete: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, complete).apply()
        _onboardingComplete.value = complete
    }

    fun setIgSilencedConfirmed(confirmed: Boolean) {
        prefs.edit().putBoolean(KEY_IG_SILENCED_CONFIRMED, confirmed).apply()
        _igSilencedConfirmed.value = confirmed
    }

    fun recordObservedIgChannelSilence(isSilent: Boolean) {
        if (_igChannelObservedSilent.value == isSilent && _igChannelObservedLoud.value == !isSilent) return
        prefs.edit()
            .putBoolean(KEY_IG_CHANNEL_SILENT, isSilent)
            .putBoolean(KEY_IG_CHANNEL_LOUD, !isSilent)
            .apply()
        _igChannelObservedSilent.value = isSilent
        _igChannelObservedLoud.value = !isSilent
    }

    fun setThemeMode(mode: ThemeMode) {
        if (_themeMode.value == mode) return
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun applyPreset(preset: RulePreset) {
        updateRules { current ->
            when (preset) {
                RulePreset.BALANCED -> current.copy(
                    allowMedia = true,
                    allowVoiceNotes = true,
                    allowMentions = true,
                    allowCalls = true,
                    quarantineReels = true,
                    quarantinePosts = true,
                    quarantineReactions = true,
                    blockSocialNoise = true
                )
                RulePreset.STRICT -> current.copy(
                    allowMedia = false,
                    allowVoiceNotes = false,
                    allowMentions = false,
                    allowCalls = true,
                    quarantineReels = true,
                    quarantinePosts = true,
                    quarantineReactions = true,
                    blockSocialNoise = true
                )
                RulePreset.MINIMAL -> current.copy(
                    allowMedia = true,
                    allowVoiceNotes = true,
                    allowMentions = true,
                    allowCalls = true,
                    quarantineReels = true,
                    quarantinePosts = false,
                    quarantineReactions = false,
                    blockSocialNoise = true
                )
            }
        }
    }

    fun updateRules(transform: (FilterRules) -> FilterRules) {
        val prev = _rules.value
        val updated = transform(prev)
        if (updated == prev) return
        saveRules(prev, updated)
        _rules.value = updated
    }

    fun addVip(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        val current = _rules.value.vipContacts
        if (current.any { it.equals(clean, ignoreCase = true) }) return false
        updateRules { it.copy(vipContacts = it.vipContacts + clean) }
        return true
    }

    fun removeVip(name: String) {
        updateRules { it.copy(vipContacts = it.vipContacts.filterNot { vip -> vip == name }.toSet()) }
    }

    fun addAllowKeyword(keyword: String): Boolean {
        val clean = keyword.trim()
        if (clean.isEmpty()) return false
        if (_rules.value.allowKeywords.any { it.equals(clean, ignoreCase = true) }) return false
        updateRules { it.copy(allowKeywords = it.allowKeywords + clean) }
        return true
    }

    fun removeAllowKeyword(keyword: String) {
        updateRules { it.copy(allowKeywords = it.allowKeywords.filterNot { k -> k == keyword }) }
    }

    fun addQuarantineKeyword(keyword: String): Boolean {
        val clean = keyword.trim()
        if (clean.isEmpty()) return false
        if (_rules.value.quarantineKeywords.any { it.equals(clean, ignoreCase = true) }) return false
        updateRules { it.copy(quarantineKeywords = it.quarantineKeywords + clean) }
        return true
    }

    fun removeQuarantineKeyword(keyword: String) {
        updateRules {
            it.copy(quarantineKeywords = it.quarantineKeywords.filterNot { k -> k == keyword })
        }
    }

    private fun loadThemeMode(): ThemeMode {
        val stored = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
        return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.LIGHT
    }

    private fun loadRules(): FilterRules {
        val allowKeywords = if (prefs.contains(KEY_ALLOW_KEYWORDS)) {
            readStringList(KEY_ALLOW_KEYWORDS)
        } else {
            FilterRules.DEFAULT_ALLOW_KEYWORDS
        }
        return FilterRules(
            allowMedia = prefs.getBoolean(KEY_ALLOW_MEDIA, true),
            allowVoiceNotes = prefs.getBoolean(KEY_ALLOW_VOICE_NOTES, true),
            allowMentions = prefs.getBoolean(KEY_ALLOW_MENTIONS, true),
            allowCalls = prefs.getBoolean(KEY_ALLOW_CALLS, true),
            quarantineReels = prefs.getBoolean(KEY_QUARANTINE_REELS, true),
            quarantinePosts = prefs.getBoolean(KEY_QUARANTINE_POSTS, true),
            quarantineReactions = prefs.getBoolean(KEY_QUARANTINE_REACTIONS, true),
            blockSocialNoise = prefs.getBoolean(KEY_BLOCK_SOCIAL_NOISE, true),
            vipContacts = readStringList(KEY_VIP_CONTACTS).toSet(),
            allowKeywords = allowKeywords,
            quarantineKeywords = readStringList(KEY_QUARANTINE_KEYWORDS)
        )
    }

    private fun saveRules(prev: FilterRules, updated: FilterRules) {
        val editor = prefs.edit()
        if (prev.allowMedia != updated.allowMedia) editor.putBoolean(KEY_ALLOW_MEDIA, updated.allowMedia)
        if (prev.allowVoiceNotes != updated.allowVoiceNotes) editor.putBoolean(KEY_ALLOW_VOICE_NOTES, updated.allowVoiceNotes)
        if (prev.allowMentions != updated.allowMentions) editor.putBoolean(KEY_ALLOW_MENTIONS, updated.allowMentions)
        if (prev.allowCalls != updated.allowCalls) editor.putBoolean(KEY_ALLOW_CALLS, updated.allowCalls)
        if (prev.quarantineReels != updated.quarantineReels) editor.putBoolean(KEY_QUARANTINE_REELS, updated.quarantineReels)
        if (prev.quarantinePosts != updated.quarantinePosts) editor.putBoolean(KEY_QUARANTINE_POSTS, updated.quarantinePosts)
        if (prev.quarantineReactions != updated.quarantineReactions) editor.putBoolean(KEY_QUARANTINE_REACTIONS, updated.quarantineReactions)
        if (prev.blockSocialNoise != updated.blockSocialNoise) editor.putBoolean(KEY_BLOCK_SOCIAL_NOISE, updated.blockSocialNoise)
        if (prev.vipContacts != updated.vipContacts) {
            editor.putString(KEY_VIP_CONTACTS, JSONArray(updated.vipContacts.toList()).toString())
        }
        if (prev.allowKeywords != updated.allowKeywords) {
            editor.putString(KEY_ALLOW_KEYWORDS, JSONArray(updated.allowKeywords).toString())
        }
        if (prev.quarantineKeywords != updated.quarantineKeywords) {
            editor.putString(KEY_QUARANTINE_KEYWORDS, JSONArray(updated.quarantineKeywords).toString())
        }
        editor.apply()
    }

    private fun readStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "dmonly_rules_prefs"
        private const val KEY_FIREWALL_ENABLED = "firewall_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_GITHUB_REPO = "github_repo_slug"
        private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        private const val KEY_IG_SILENCED_CONFIRMED = "ig_silenced_confirmed"
        private const val KEY_IG_CHANNEL_LOUD = "ig_channel_observed_loud"
        private const val KEY_IG_CHANNEL_SILENT = "ig_channel_observed_silent"
        private const val KEY_THEME_MODE = "theme_mode"

        private const val KEY_ALLOW_MEDIA = "rule_allow_media"
        private const val KEY_ALLOW_VOICE_NOTES = "rule_allow_voice_notes"
        private const val KEY_ALLOW_MENTIONS = "rule_allow_mentions"
        private const val KEY_ALLOW_CALLS = "rule_allow_calls"
        private const val KEY_QUARANTINE_REELS = "rule_quarantine_reels"
        private const val KEY_QUARANTINE_POSTS = "rule_quarantine_posts"
        private const val KEY_QUARANTINE_REACTIONS = "rule_quarantine_reactions"
        private const val KEY_BLOCK_SOCIAL_NOISE = "rule_block_social_noise"
        private const val KEY_VIP_CONTACTS = "rule_vip_contacts"
        private const val KEY_ALLOW_KEYWORDS = "rule_allow_keywords"
        private const val KEY_QUARANTINE_KEYWORDS = "rule_quarantine_keywords"
    }
}
