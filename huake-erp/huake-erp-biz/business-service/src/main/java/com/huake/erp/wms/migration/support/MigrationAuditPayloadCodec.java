package com.huake.erp.wms.migration.support;

import com.huake.erp.wms.migration.model.MigrationCompressedAuditPayload;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.DeflaterOutputStream;

/**
 * 无损压缩本地成本审计的JDBC参数，不改变库中原文及业务摘要。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
public final class MigrationAuditPayloadCodec {
    private MigrationAuditPayloadCodec() {
    }

    /**
     * 按MySQL COMPRESS格式编码原始UTF-8字节，并携带独立长度与摘要供数据库强校验。
     *
     * @param payload 不做JSON解析或规范化的审计原文
     * @return 仅供本次写入使用的压缩参数及原文校验值
     */
    public static MigrationCompressedAuditPayload compress(String payload) {
        if (payload == null) {
            return new MigrationCompressedAuditPayload(null, -1, null);
        }
        byte[] raw = payload.getBytes(StandardCharsets.UTF_8);
        try {
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw));
            if (raw.length == 0) {
                return new MigrationCompressedAuditPayload(raw, 0, digest);
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            // MySQL长度头为四字节小端；原数值、JSON格式与转义全部只作为原文字节处理。
            for (int index = 0; index < Integer.BYTES; index++) {
                output.write((raw.length >>> (index * Byte.SIZE)) & 0xff);
            }
            try (DeflaterOutputStream deflater = new DeflaterOutputStream(output)) {
                deflater.write(raw);
            }
            byte[] compressed = output.toByteArray();
            // 与MySQL COMPRESS一致，保护压缩流末尾空格；UNCOMPRESS允许该结束标记。
            if (compressed[compressed.length - 1] == ' ') {
                output.write('.');
                compressed = output.toByteArray();
            }
            return new MigrationCompressedAuditPayload(compressed, raw.length, digest);
        } catch (IOException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("REPAIR_AUDIT_COMPRESSION_FAILED", exception);
        }
    }
}
