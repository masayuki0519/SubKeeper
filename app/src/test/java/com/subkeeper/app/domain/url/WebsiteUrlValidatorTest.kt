package com.subkeeper.app.domain.url

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebsiteUrlValidatorTest {

    @Test
    fun `空文字はnullになる`() {
        assertNull(WebsiteUrlValidator.normalize(""))
        assertNull(WebsiteUrlValidator.normalize("   "))
    }

    @Test
    fun `httpsのURLはそのまま採用される`() {
        assertEquals("https://www.netflix.com", WebsiteUrlValidator.normalize("https://www.netflix.com"))
    }

    @Test
    fun `httpのURLはhttpsに読み替えられる`() {
        assertEquals("https://example.com", WebsiteUrlValidator.normalize("http://example.com"))
    }

    @Test
    fun `スキーム省略はhttpsが補われる`() {
        assertEquals("https://example.com", WebsiteUrlValidator.normalize("example.com"))
    }

    @Test
    fun `前後の空白は無視される`() {
        assertEquals("https://example.com", WebsiteUrlValidator.normalize("  example.com  "))
    }

    @Test
    fun `ホストを持たない不正な入力はnullになる`() {
        assertNull(WebsiteUrlValidator.normalize("not a url"))
        assertNull(WebsiteUrlValidator.normalize("https://"))
        assertNull(WebsiteUrlValidator.normalize("ftp://"))
    }

    @Test
    fun `ドットを含まないホストは不正として扱う`() {
        assertNull(WebsiteUrlValidator.normalize("localhost"))
    }
}
