package com.huake.erp.mail.pool.impl;
import com.huake.erp.mail.config.MailPoolConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MailPoolConfigTest {

    @Autowired
    private MailPoolConfig config;

    @Test
    void contextLoads() {
        assertNotNull(config);
    }

    @Test
    void testDefaultValuesBoundToTopLevelFields() {
        // defaults come from top-level fields
        assertEquals(50, config.getMaxTotal());
        assertEquals(5, config.getMaxIdle());
        assertEquals(2, config.getMinIdle());
        assertEquals(30000, config.getConnectionTimeout());
    }

    @Test
    void testGetConfigForUnknownUsesDefaults() {
        MailPoolConfig.PoolProperties p = config.getConfigFor("imap.unknown.com");
        assertEquals(50, p.getMaxTotal());
        assertEquals(5, p.getMaxIdle());
        assertEquals(2, p.getMinIdle());
        assertEquals(30000, p.getConnectionTimeout());
    }

    @Test
    void testBrandSpecificOverrides() {
        MailPoolConfig.PoolProperties gmail = config.getConfigFor("imap.gmail.com");
        assertEquals(15, gmail.getMaxTotal());
        assertEquals(1, gmail.getMaxIdle());
        assertEquals(1, gmail.getMinIdle());
        // ensure other fields fallback to defaults
        assertEquals(30000, gmail.getConnectionTimeout());

        MailPoolConfig.PoolProperties qq = config.getConfigFor("imap.qq.com");
        assertEquals(45, qq.getMaxTotal());           // overridden
        assertEquals(5, qq.getMaxIdle());             // inherited
        assertEquals(2, qq.getMinIdle());             // inherited
    }

    @Test
    void testMultipleBrandAlias() {
        MailPoolConfig.PoolProperties alias = config.getConfigFor("imap.263.net");
        assertEquals(45, alias.getMaxTotal());
    }
}
