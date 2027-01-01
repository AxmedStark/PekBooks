package az.pekstudios.pekbooks.core.book

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PageCleanerTest {

    @Test
    fun `nothing that runs is left`() {
        val page = clean(
            """
            <script>bad()</script><SCRIPT src="bad.js"/>
            <x:script xmlns:x="http://www.w3.org/1999/xhtml">bad()</x:script>
            <p onclick="bad()" ONLOAD="bad()">text</p>
            <a href="java&#10;script:bad()">one</a> <a href=" JavaScript:bad()">two</a>
            <iframe src="bad.html"></iframe><object data="bad.svg"></object><embed src="bad.svg"/>
            <svg xmlns="http://www.w3.org/2000/svg"><set attributeName="href" to="javascript:bad()"/>
            <foreignObject>bad</foreignObject><a xlink:href="javascript:bad()">three</a></svg>
            """,
        )

        assertThat(page).doesNotContain("bad")
        assertThat(page).contains("<p>text</p>")
        assertThat(page).contains("<a>one</a> <a>two</a>")
    }

    @Test
    fun `nothing is loaded from the internet`() {
        val page = clean(
            """
            <img src="https://spy.test/a.png"/><img src="//spy.test/a.png"/><img src="\\spy.test/a.png"/>
            <img srcset="https://spy.test/a.png 2x"/><video poster="http://spy.test/a.png"></video>
            <p style="background: url(https://spy.test/a.png)">text</p>
            <style>@import "https://spy.test/a.css"; p { background: url('//spy.test/a.png') }</style>
            """,
        )

        assertThat(page).doesNotContain("spy.test")
    }

    @Test
    fun `the page cannot send itself or the reader away`() {
        val page = clean(
            """<form action="https://spy.test"><p>kept</p><input name="a"/></form>""",
            head = """<base href="https://spy.test/"/><meta http-equiv="refresh" content="0;url=https://spy.test"/>
                <link rel="prefetch" href="https://spy.test"/>""",
        )

        assertThat(page).doesNotContain("spy.test")
        assertThat(page).contains("<p>kept</p>")
    }

    @Test
    fun `pictures, styles, places and links of the book stay`() {
        val page = clean(
            """<p id="a" class="b" style="color: red">x<img src="../a.png" alt="A"/></p>""" +
                """<img src="data:image/png;base64,AAAA"/>""" +
                """<a href="c2.xhtml#n1">1</a><a href="https://example.com/">2</a>""",
            head = """<link rel="stylesheet" href="book.css"/><meta name="viewport" content="width=600"/>""" +
                """<style>p &gt; b { color: red }</style>""",
        )

        assertThat(page).contains("""<p id="a" class="b" style="color: red">x<img src="../a.png" alt="A" /></p>""")
        assertThat(page).contains("""<img src="data:image/png;base64,AAAA" />""")
        assertThat(page).contains("""<a href="c2.xhtml?jump#n1">1</a><a href="https://example.com/">2</a>""")
        assertThat(page).contains("""<link rel="stylesheet" href="book.css" />""")
        assertThat(page).contains("""<meta name="viewport" content="width=600" />""")
        assertThat(page).contains("p &gt; b { color: red }")
    }

    @Test
    fun `the rules are the first thing in the page`() {
        assertThat(clean("<p>a</p>", head = "<title>t</title>"))
            .contains("""<head><meta http-equiv="Content-Security-Policy" content="$RULES_FOR_PAGE" /><title>""")
        assertThat(PageCleaner.cleanPage("only text".toByteArray()).decodeToString()).contains(RULES_FOR_PAGE)
    }

    @Test
    fun `an empty place does not swallow the text after it`() {
        val page = clean("""<p><a id="n1"/>text</p><p>more</p>""")

        assertThat(page).containsMatch("""<a id="n1"(></a>| />)text</p><p>more</p>""")
    }

    @Test
    fun `a page that is HTML and not XHTML becomes XHTML`() {
        val html = "<html><body><p>one<br>two<p>three</body></html>"
        val page = PageCleaner.cleanPage(html.toByteArray()).decodeToString()

        assertThat(page).contains("<p>one<br />two</p><p>three</p>")
    }

    @Test
    fun `letters of old encodings and entities are read right`() {
        val start = """<?xml version="1.0" encoding="windows-1251"?><!DOCTYPE html [<!ENTITY x "<script/>">]>"""
        val text = "$start<html><body><p>Книга&nbsp;1 &x;</p></body></html>"
        val page = PageCleaner.cleanPage(text.toByteArray(charset("windows-1251")))

        assertThat(page.decodeToString()).containsMatch("<p>Книга(\u00A0|&#xa0;)1 &amp;x;</p>")
        assertThat(page.decodeToString()).doesNotContain("ENTITY")
    }

    @Test
    fun `an SVG picture is cleaned and stays a picture`() {
        val drawing = PageCleaner.cleanDrawing(
            """<?xml version="1.0"?><svg xmlns="http://www.w3.org/2000/svg" onload="bad()"><script>bad()</script>
            <image href="https://bad.test/a.png"/><linearGradient id="g"/><rect fill="url(#g)"/></svg>""".toByteArray(),
        ).decodeToString()

        assertThat(drawing).doesNotContain("bad")
        assertThat(drawing).startsWith("<svg")
        assertThat(drawing).contains("linearGradient")
        assertThat(drawing).contains("""fill="url(#g)"""")
    }

    @Test
    fun `signs that Readium cannot read are written in another way`() {
        val page = clean("""<img src="map [2].png"/><a href="100%.xhtml#a|b">1</a><img src="a%20b.png"/>""")

        assertThat(page).contains("""src="map %5B2%5D.png"""")
        assertThat(page).contains("""href="100%25.xhtml?jump#a%7Cb"""")
        assertThat(page).contains("""src="a%20b.png"""")
    }

    /** Otherwise the web view jumps by itself, and the reader cannot bring the user back. */
    @Test
    fun `a link to a place, even in the same page, goes through the reader`() {
        val page = clean(
            """<a href="#n1">1</a><a href="c1.xhtml#n1">2</a><a href="c2.xhtml?a=b#n1">3</a>""" +
                """<a href="c2.xhtml">4</a><a href="https://example.com/#n1">5</a>""" +
                """<svg><use href="#n1"/></svg>""",
        )

        assertThat(page).contains(
            """<a href="?jump#n1">1</a><a href="c1.xhtml?jump#n1">2</a><a href="c2.xhtml?a=b#n1">3</a>""" +
                """<a href="c2.xhtml">4</a><a href="https://example.com/#n1">5</a>""",
        )
        assertThat(page).contains("""<use href="#n1"""")
    }

    /** Going down so far would crash the app. */
    @Test
    fun `parts inside of parts without an end are cut off, but the text stays`() {
        val deep = "<b>".repeat(DEEP) + "text" + "</b>".repeat(DEEP)

        assertThat(clean("<p>$deep</p>")).contains("text")
        assertThat(clean("<br><p>$deep</p>")).contains("text")
        PageCleaner.cleanDrawing(("<svg>" + "<g>".repeat(DEEP) + "</g>".repeat(DEEP) + "</svg>").toByteArray())
    }

    private fun clean(body: String, head: String = ""): String = PageCleaner.cleanPage(
        """<html xmlns="http://www.w3.org/1999/xhtml"><head>$head</head><body>${body.trimIndent()}</body></html>"""
            .toByteArray(),
    ).decodeToString()
}

internal const val DEEP = 50_000
