package net.kollnig.reddblockandroid.service

import net.kollnig.reddblockandroid.util.prefs

internal object OpeningPause {
    var selected: Set<String>
        get() = prefs.getStringSet("opening_apps", emptySet()).orEmpty()
        set(value) {
            val edit = prefs.edit().putStringSet("opening_apps", value)
            (selected - value).forEach { edit.remove("opening_until:$it") }
            edit.apply()
        }

    private const val SITE = "site:"
    fun websiteKey(domain: String) = SITE + domain
    fun isWebsite(key: String) = key.startsWith(SITE)
    fun domain(key: String) = key.removePrefix(SITE)

    // The broadest selected domain owns the grace period, including nested selections.
    fun matchWebsite(host: String, selection: Set<String>): String? {
        var domain = host
        var match: String? = null
        while ('.' in domain) {
            val key = websiteKey(domain)
            if (key in selection) match = key
            domain = domain.substringAfter('.')
        }
        return match
    }

    val shown get() = prefs.getInt("opening_shown", 0)
    val declined get() = prefs.getInt("opening_declined", 0)
    val completed get() = prefs.getInt("opening_completed", 0)

    fun show() = prefs.edit().putInt("opening_shown", shown + 1).apply()
    fun decline() = prefs.edit().putInt("opening_declined", declined + 1).apply()
    fun until(key: String) = prefs.getLong("opening_until:$key", 0)
    fun graceUntil(now: Long) = now + 10 * 60_000L

    fun complete(key: String) {
        prefs.edit()
            .putLong("opening_until:$key", graceUntil(System.currentTimeMillis()))
            .putInt("opening_completed", completed + 1)
            .apply()
    }
}

internal class OpeningVisits {
    private var current: String? = null

    fun adopt(pkg: String?) {
        current = pkg
    }

    fun enter(pkg: String, now: Long, until: Long, blocked: Boolean): Boolean {
        if (pkg == current) return false
        current = pkg
        return !blocked && now >= until
    }
}

internal class OpeningCountdown(var deadline: Long? = null) {
    fun start(now: Long) {
        if (deadline == null) deadline = now + 10_000
    }

    fun remaining(now: Long) = deadline?.let { (it - now).coerceAtLeast(0) }
}
