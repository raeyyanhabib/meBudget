package com.mebudget.app.util

/**
 * External informational links opened only when the user explicitly taps them.
 * The app itself holds zero network permissions and never makes requests in the background.
 */
object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/raeyyanhabib/meBudget"

    /** Live standalone privacy policy hosted on Vercel. */
    const val PRIVACY_POLICY_WEB_URL = "https://mebudget-privacypolicy.vercel.app/"

    const val SUGGESTIONS_EMAIL = "Zilevointeractives@gmail.com"
    const val SUGGESTIONS_MAILTO =
        "mailto:$SUGGESTIONS_EMAIL?subject=meBudget%20Suggestions"
}
