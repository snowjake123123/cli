package com.huake.erp.mail.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 正文只留本封新写的内容
 *
 * @author ai
 * @since 2026-11-16
 */
class MailTextUtilTest {

    @Test
    void cutsQuotedHistory() {
        assertEquals("Price is USD 8.6", MailTextUtil.newContent(
                "<p>Price is USD 8.6</p><!-- 1731700000000 --><p>Best regards</p><!-- history content --><p>old</p>", 3000));
        assertEquals("Hi Tom,\nSee below.", MailTextUtil.newContent(
                "<div>Hi Tom,<br>See below.</div><div class=\"gmail_quote\">On Mon wrote: old</div>", 3000));
        assertEquals("Thanks", MailTextUtil.newContent(
                "<p>Thanks</p><div id=\"divRplyFwdMsg\"><b>From:</b> a</div>", 3000));
        assertEquals("好的", MailTextUtil.newContent("好的<br>------------------ 原始邮件 ------------------<br>发件人: x", 3000));
        assertEquals("OK", MailTextUtil.newContent("OK<br><br>From: Tom<br>Sent: Monday<br>To: me<br>old text", 3000));
        assertEquals("Sure", MailTextUtil.newContent("Sure<br>On Mon, Nov 10, 2026 at 9:00 AM Tom &lt;t@x.com&gt; wrote:<br>&gt; old", 3000));
        assertEquals("abc", MailTextUtil.newContent("<p>abc</p><p>&gt; quote</p>", 3));
        assertEquals("abc…", MailTextUtil.newContent("abcdef", 3));
    }

    @Test
    void plainText() {
        assertEquals("a & b\n\nc", MailTextUtil.toPlainText("<style>x{}</style><p>a &amp; b</p><p></p><p></p><p>c</p>"));
    }
}
