package app.orcaandroid.net

import org.junit.Assert.assertEquals
import org.junit.Test

class BambuLoginPageTest {

    @Test fun signInUrlUsesRegionHostAndUiLanguage() {
        assertEquals(
            "https://bambulab.cn/zh-CN/sign-in",
            BambuLoginPage.signInUrl("https://bambulab.cn/", "zh-CN"),
        )
        assertEquals(
            "https://bambulab.com/en/sign-in",
            BambuLoginPage.signInUrl("https://bambulab.com", "en"),
        )
    }

    @Test fun signInUrlKeepsExistingPathAndFallsBackToGlobalHost() {
        assertEquals(
            "https://bambulab.cn/zh-CN/sign-in",
            BambuLoginPage.signInUrl("https://bambulab.cn/zh-CN/sign-in", "en"),
        )
        assertEquals(
            "https://bambulab.com/en/sign-in",
            BambuLoginPage.signInUrl("", "en"),
        )
        assertEquals(
            "https://bambulab.com/en/sign-in",
            BambuLoginPage.signInUrl("https://bambulab.com/", ""),
        )
    }

    @Test fun userAgentLanguageUsesPrimarySubtagOnly() {
        assertEquals("zh", BambuLoginPage.userAgentLanguage("zh-CN"))
        assertEquals("en", BambuLoginPage.userAgentLanguage("en"))
    }
}
