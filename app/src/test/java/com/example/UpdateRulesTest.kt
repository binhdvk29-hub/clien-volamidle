package com.example

import com.example.update.AppUpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateRulesTest {

    @Test
    fun trustedGithubUrlAllowsOfficialHostsAndRejectsForeignHosts() {
        val good = listOf(
            "https://api.github.com/repos/x/y/releases/latest",
            "https://github.com/x/y/releases/download/v5.5.7/app.apk",
            "https://release-assets.githubusercontent.com/github-production-release-asset/1?x=1",
            "https://objects.githubusercontent.com/whatever",
            "https://github.com:443/x.apk"
        )
        for (url in good) {
            assertTrue("Phải chấp nhận $url", AppUpdateManager.isTrustedGithubUrl(url))
        }

        val bad = listOf(
            "http://github.com/x.apk",
            "https://github.com:8443/x.apk",
            "https://github.com.evil.example/x.apk",
            "https://evilgithub.com/x.apk",
            "https://release-assets.githubusercontent.com.attacker.test/x",
            "https://example.com/x.apk",
            "https://api.github.com@attacker.test/x.apk"
        )
        for (url in bad) {
            assertFalse("Phải từ chối $url", AppUpdateManager.isTrustedGithubUrl(url))
        }
    }

    @Test
    fun isRemoteNewerComparesNumericVersionTuplesAcrossChannels() {
        assertTrue(AppUpdateManager.isRemoteNewer("5.5.7", "5.5.6"))
        assertTrue(AppUpdateManager.isRemoteNewer("v5.10.0", "5.9.9"))
        assertTrue(AppUpdateManager.isRemoteNewer("v5.5.7-test", "5.5.6-test"))
        assertFalse(AppUpdateManager.isRemoteNewer("5.5.6", "5.5.6-test"))
        assertFalse(AppUpdateManager.isRemoteNewer("5.5.5", "5.5.6"))
    }
}
