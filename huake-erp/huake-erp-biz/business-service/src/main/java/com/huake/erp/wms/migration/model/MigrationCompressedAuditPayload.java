package com.huake.erp.wms.migration.model;

/**
 * 仅用于审计参数传输的压缩原文，落库前由数据库校验并还原。
 *
 * @param compressedBytes MySQL COMPRESS兼容的长度头与zlib字节，原文null时为null
 * @param originalLength  原文UTF-8字节数，-1表示原文null
 * @param originalDigest  原文UTF-8字节的SHA-256，原文null时为null
 * @author kimi0614
 * @since 2026-10-18
 */
public record MigrationCompressedAuditPayload(byte[] compressedBytes, int originalLength, String originalDigest) {
}
