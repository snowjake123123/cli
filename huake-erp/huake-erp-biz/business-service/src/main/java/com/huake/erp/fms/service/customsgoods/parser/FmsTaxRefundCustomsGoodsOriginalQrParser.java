package com.huake.erp.fms.service.customsgoods.parser;

import com.huake.erp.common.tools.util.ZXingUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 报关单证原件解析器。
 * <p>
 * 输入原件文件（pdf/jpg/jpeg/png，可含 1 个 zip 压缩包，zip 内不嵌套压缩包），
 * 通过二维码识别报关单号（{@link ZXingUtil#decodeRawText} 通用原文解码），
 * 识别失败回退文件名匹配；文件名与二维码均未命中 18 位数字的记为未识别（不挂票，R-05/D-06）。
 * 18 位报关单号允许尾缀：同文本命中多个 18 位数字段时取第一个。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
public final class FmsTaxRefundCustomsGoodsOriginalQrParser {

    /** 支持的原件格式（R-05） */
    public static final Set<String> ORIGINAL_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    private static final Set<String> ZIP_EXTENSIONS = Set.of("zip");

    /** 单个原件大小上限 10MB（R-05） */
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024L;

    /** 一次导入原件数量上限（R-05） */
    public static final int MAX_FILES = 200;

    /** 18 位报关单号（前后不得紧跟数字，避免命中更长编号的片段） */
    private static final Pattern CUSTOMS_NO_PATTERN = Pattern.compile("(?<!\\d)\\d{18}(?!\\d)");

    /**
     * ZIP 条目名编码回退字符集：Windows 中文环境打包的 zip 条目名按 GBK 写入且无 EFS 标志，
     * JDK 默认按 UTF-8 解码会抛 malformed input（同 {@code InvoiceBatchParser} 的兼容处理）。
     */
    private static final Charset ZIP_FALLBACK_CHARSET = Charset.forName("GBK");

    private FmsTaxRefundCustomsGoodsOriginalQrParser() {
    }

    /**
     * 批量解析原件文件。
     *
     * @param inputs 顶层原件输入（已加载字节）
     * @return 解析结果；parsed 为全部条目（含未识别的），errors 为文件级/条目级错误文案
     */
    public static ParseResult parse(List<OriginalInput> inputs) {
        ParseResult result = new ParseResult();
        if (inputs == null || inputs.isEmpty()) {
            return result;
        }
        for (OriginalInput input : inputs) {
            if (input.getContent() == null || input.getContent().length == 0) {
                continue;
            }
            String ext = getExtension(input.getFileName());
            if (ZIP_EXTENSIONS.contains(ext)) {
                // zip 顶层不校验单文件大小（zip 本身可较大），内层条目逐个校验
                parseZip(input.getContent(), input.getFileName(), result);
            } else {
                parseSingle(input.getFileId(), input.getFileName(), input.getContent(), ext, result);
            }
        }
        return result;
    }

    /**
     * 解析单个非 zip 原件：格式/大小校验 + 二维码识别。
     */
    private static void parseSingle(Long fileId, String fileName, byte[] content, String ext, ParseResult result) {
        if (!ORIGINAL_EXTENSIONS.contains(ext)) {
            result.getErrors().add(fileName + "：不支持的原件格式（仅支持 pdf/jpg/jpeg/png）");
            return;
        }
        if (content.length > MAX_FILE_SIZE) {
            result.getErrors().add(fileName + "：文件超过 10MB 大小限制");
            return;
        }
        result.getParsed().add(buildParsed(fileId, fileName, content, ext));
    }

    /**
     * 解析 zip 压缩包（内层不嵌套压缩包，条目计数与单大小受限）。
     */
    private static void parseZip(byte[] zipBytes, String zipName, ParseResult result) {
        ZipParseOutcome outcome = doParseZip(zipBytes, zipName, result, StandardCharsets.UTF_8);
        if (outcome == ZipParseOutcome.CHARSET_MISMATCH) {
            log.warn("zip 条目名非 UTF-8 编码，尝试按 GBK 重新解析: {}", zipName);
            ZipParseOutcome retry = doParseZip(zipBytes, zipName, result, ZIP_FALLBACK_CHARSET);
            if (retry == ZipParseOutcome.CHARSET_MISMATCH) {
                result.getErrors().add(zipName + "：压缩包条目名编码无法识别");
            }
        }
    }

    private static ZipParseOutcome doParseZip(byte[] zipBytes, String zipName, ParseResult result, Charset charset) {
        try (ZipInputStream zis = new ZipInputStream(
                new BufferedInputStream(new ByteArrayInputStream(zipBytes)), charset)) {
            ZipEntry entry;
            while ((entry = nextEntry(zis)) != null) {
                if (entry.isDirectory() || isJunkEntry(entry.getName())) {
                    continue;
                }
                String entryName = Paths.get(entry.getName()).getFileName().toString();
                String ext = getExtension(entryName);
                if (ZIP_EXTENSIONS.contains(ext)) {
                    result.getErrors().add(zipName + "：压缩包内嵌套压缩包「" + entryName + "」，不导入该条目");
                    continue;
                }
                if (result.getParsed().size() >= MAX_FILES) {
                    result.getErrors().add(zipName + "：原件总数超过 " + MAX_FILES + " 个上限");
                    return ZipParseOutcome.DONE;
                }
                byte[] content = readAllBytes(zis);
                parseSingle(null, entryName, content, ext, result);
            }
            return ZipParseOutcome.DONE;
        } catch (IOException e) {
            // UTF-8 下条目名非法字节会以 IllegalArgumentException 形式抛出，捕获后转信号由上层回退 GBK
            log.warn("zip 解析异常（可能为条目名编码问题）: {}", e.getMessage());
            return ZipParseOutcome.CHARSET_MISMATCH;
        } catch (IllegalArgumentException e) {
            log.warn("zip 条目名解码失败（按 {}），需回退字符集: {}", charset, e.getMessage());
            return ZipParseOutcome.CHARSET_MISMATCH;
        }
    }

    /**
     * 二维码识别 + 文件名兜底，构建单个原件解析结果（识别失败时 customsNo 为 null）。
     */
    private static OriginalParsed buildParsed(Long fileId, String fileName, byte[] content, String ext) {
        String customsNo = null;
        String recognizeSource = RecognizeSource.NONE;
        try {
            String qrText = ZXingUtil.decodeRawText(content, ext);
            customsNo = matchCustomsNo(qrText);
            if (customsNo != null) {
                recognizeSource = RecognizeSource.QR;
            }
        } catch (Exception e) {
            log.warn("原件二维码识别异常, fileName={}", fileName, e);
        }
        if (customsNo == null) {
            customsNo = matchCustomsNo(fileName);
            if (customsNo != null) {
                recognizeSource = RecognizeSource.FILENAME;
            }
        }
        OriginalParsed parsed = new OriginalParsed();
        parsed.setFileId(fileId);
        parsed.setFileName(fileName);
        parsed.setMd5(md5(content));
        parsed.setContent(content);
        parsed.setCustomsNo(customsNo);
        parsed.setRecognizeSource(recognizeSource);
        return parsed;
    }

    /**
     * 从文本中提取 18 位报关单号（允许尾缀），未命中返回 null。
     */
    public static String matchCustomsNo(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        Matcher matcher = CUSTOMS_NO_PATTERN.matcher(text);
        return matcher.find() ? matcher.group() : null;
    }

    private static String md5(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(content);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 算法不可用", e);
        }
    }

    private static String getExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    private static boolean isJunkEntry(String entryName) {
        return entryName.contains("__MACOSX") || entryName.startsWith(".")
                || entryName.contains("/.") || entryName.endsWith(".DS_Store");
    }

    private static ZipEntry nextEntry(ZipInputStream zis) throws IOException {
        try {
            return zis.getNextEntry();
        } catch (IllegalArgumentException e) {
            throw new IOException("zip 条目名解码失败: " + e.getMessage(), e);
        }
    }

    private static byte[] readAllBytes(java.io.InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        while ((len = is.read(buffer)) > 0) {
            baos.write(buffer, 0, len);
        }
        return baos.toByteArray();
    }

    /** 识别来源：QR-二维码、FILENAME-文件名兜底、NONE-未识别 */
    public static final class RecognizeSource {
        public static final String QR = "QR";
        public static final String FILENAME = "FILENAME";
        public static final String NONE = "NONE";

        private RecognizeSource() {
        }
    }

    private enum ZipParseOutcome {
        DONE, CHARSET_MISMATCH
    }

    /** 顶层原件输入 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OriginalInput {

        /** 顶层文件对应的 sys_file.fileId（zip 内条目为 null） */
        private Long fileId;

        private String fileName;

        private byte[] content;
    }

    /** 单个原件解析结果 */
    @Data
    public static class OriginalParsed {

        /** 顶层文件 sys_file.fileId（zip 内条目为 null，confirm 时需上传文件服务） */
        private Long fileId;

        private String fileName;

        /** 文件 MD5（32 位小写），去重用 */
        private String md5;

        private byte[] content;

        /** 识别出的报关单号，未识别为 null */
        private String customsNo;

        /** 识别来源：QR / FILENAME / NONE */
        private String recognizeSource;
    }

    /** 解析结果 */
    @Data
    public static class ParseResult {

        /** 全部解析条目（含未识别的） */
        private List<OriginalParsed> parsed = new ArrayList<>();

        /** 文件级/条目级错误文案（格式不支持、超限、嵌套 zip 等） */
        private List<String> errors = new ArrayList<>();
    }
}
