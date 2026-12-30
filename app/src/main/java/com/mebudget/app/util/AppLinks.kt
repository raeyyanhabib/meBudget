package com.mebudget.app.util

/**
 * External informational links opened only when the user explicitly taps them.
 * The app itself holds zero network permissions and never makes requests in the background.
 */
object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/raeyyanhabib/meBudget"

    /** Replace this URL once the standalone privacy-policy/index.html is live on Vercel. */
    const val PRIVACY_POLICY_WEB_URL = "https://mebudget-privacy.vercel.app"

    const val SUGGESTIONS_EMAIL = "raeyyanhabib12@gmail.com"
    const val SUGGESTIONS_MAILTO =
        "mailto:$SUGGESTIONS_EMAIL?subject=meBudget%20Suggestions"
}
