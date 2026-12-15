package com.huake.erp.qlprint;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 与久火云印 server/auth/signature.js 逐字节一致：向量由久火云印的 canonical + HMAC 算出
 *
 * @author kian
 * @since 2026-11-06
 */
public class QlPrintSignerTest {

    private final QlPrintSigner signer = new QlPrintSigner("jiufire-erp", "test-secret");

    @Test
    public void sameAsQlPrint() {
        byte[] body = "{\"x\":\"中\"}".getBytes(StandardCharsets.UTF_8);
        String text = QlPrintSigner.canonical("post", "/internal/v1/tickets?a=1", 1700000000000L, "abcdefgh12345678", body);
        assertEquals("POST\n/internal/v1/tickets?a=1\n1700000000000\nabcdefgh12345678\nd261dcc1e1c18b97057cf1eb14f4da4901f1b56cf5b983188cb22eff9e23626d", text);
        assertEquals("f54b9b1dff4c986041ef57b21f7a4e610fd6192ec9d8d143f57d1dec6b485f4f", signer.hmac(text));
    }

    @Test
    public void verifyAndReplay() {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        Map<String, String> h = signer.sign("GET", "/qp/auth", body);
        Set<String> seen = new HashSet<>();
        assertTrue(signer.verify("GET", "/qp/auth", h::get, body, seen::add));
        assertFalse("同一随机串第二次拒绝", signer.verify("GET", "/qp/auth", h::get, body, seen::add));
        assertFalse("路径不同拒绝", signer.verify("GET", "/qp/payload", h::get, body, n -> true));
        assertFalse("别的接入方拒绝", new QlPrintSigner("other", "test-secret").verify("GET", "/qp/auth", h::get, body, n -> true));
    }
}
