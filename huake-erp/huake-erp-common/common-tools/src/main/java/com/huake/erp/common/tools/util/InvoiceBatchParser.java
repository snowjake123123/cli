package com.huake.erp.common.tools.util;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FmsErrorCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 发票附件批量解析工具类
 * <p>
 * 支持多文件输入、ZIP 递归解压、统一格式校验、嵌套层级校验
 * 发票号码与附件支持一对多关系
 * </p>
 */
@Slf4j
public final class InvoiceBatchParser {

    private static final Set<String> INVOICE_EXTENSIONS = Set.of("pdf", "ofd", "xml");
    private static final Set<String> ARCHIVE_EXTENSIONS = Set.of("zip");
    /**
     * ZIP条目名编码回退字符集。
     * <p>Windows中文环境直接"发送到→压缩(zipped)文件夹"生成的压缩包，条目名按GBK(CP936)写入且不带
     * 语言编码标志位(EFS)，JDK ZipInputStream默认按UTF-8解码会抛
     * IllegalArgumentException: malformed input off : 0, length : 1</p>
     */
    private static final Charset ZIP_FALLBACK_CHARSET = Charset.forName("GBK");
    private static final int MAX_ZIP_NEST_LEVEL = 2;
    private static final long MAX_INVOICE_FILE_SIZE = 50 * 1024 * 1024L;
    private static final long MAX_ZIP_FILE_SIZE = 500 * 1024 * 1024L;
    private static final String TEMP_FILE_PREFIX = "invoice_";
    /**
     * 发票号码最小位数（老票号8位、数电票号20位），低于该长度的连续数字段（如序号1、2）不作为发票号候选
     */
    private static final int MIN_INVOICE_NO_DIGITS = 8;
    private static final Pattern CONTINUOUS_DIGITS_PATTERN = Pattern.compile("\\d{" + MIN_INVOICE_NO_DIGITS + ",}");

    private InvoiceBatchParser() {
    }

    /**
     * 解析多个附件文件（支持一对多）
     * <p>同一个发票号码可对应多个附件</p>
     *
     * @param files 附件文件列表
     * @return Map<发票号码（小写）, 附件信息列表>
     * @throws IOException IO异常
     */
    public static Map<String, List<AttachmentInfo>> parseFromFiles(Map<Long, MultipartFile> files) throws IOException {
        if (files == null || files.isEmpty()) {
            return Collections.emptyMap();
        }

        // 1. 顶层格式一致性预检
        Set<String> topLevelExts = new HashSet<>();
        for (MultipartFile file : files.values()) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String ext = getExtension(file.getOriginalFilename()).toLowerCase();
            if (!INVOICE_EXTENSIONS.contains(ext) && !ARCHIVE_EXTENSIONS.contains(ext)) {
                throw new ServiceException(FmsErrorCode.E70950);
            }
            topLevelExts.add(ext);
        }

        boolean hasZip = topLevelExts.contains("zip");
        if (hasZip && topLevelExts.size() > 1) {
            throw new ServiceException(FmsErrorCode.E70963);
        }

        // 2. 逐个解析
        Map<String, List<AttachmentInfo>> result = new LinkedHashMap<>();
        String detectedFormat = null;

        for (Map.Entry<Long, MultipartFile> entry : files.entrySet()) {
            MultipartFile file = entry.getValue();
            Long fileId = entry.getKey();
            if (file == null || file.isEmpty()) {
                continue;
            }
            String ext = getExtension(file.getOriginalFilename()).toLowerCase();
            byte[] content = file.getBytes();

            if (ARCHIVE_EXTENSIONS.contains(ext)) {
                if (content.length > MAX_ZIP_FILE_SIZE) {
                    throw new ServiceException(FmsErrorCode.E70961);
                }
                ZipParseResult zipResult = extractZip(content, 1, detectedFormat);
                if (detectedFormat == null) {
                    detectedFormat = zipResult.getDetectedFormat();
                } else if (zipResult.getDetectedFormat() != null && !detectedFormat.equals(zipResult.getDetectedFormat())) {
                    throw new ServiceException(FmsErrorCode.E70953);
                }
                // 合并嵌套ZIP结果（相同发票号码的附件合并到同一列表）
                mergeAttachmentMaps(result, zipResult.getAttachments());
            } else {
                if (content.length > MAX_INVOICE_FILE_SIZE) {
                    throw new ServiceException(FmsErrorCode.E70962);
                }
                if (detectedFormat == null) {
                    detectedFormat = ext;
                } else if (!detectedFormat.equals(ext)) {
                    throw new ServiceException(FmsErrorCode.E70953);
                }
                AttachmentInfo invoiceInfo = buildAttachmentInfo(fileId, file.getOriginalFilename(), content);
                for (String invoiceNo : extractInvoiceNoCandidates(file.getOriginalFilename())) {
                    addAttachment(result, invoiceNo.toLowerCase(), invoiceInfo);
                }
            }
        }

        return result;
    }
    /**
     * 递归统计 ZIP 内所有发票文件总数（包含嵌套 ZIP）
     * <p>条目名编码先按 UTF-8 尝试，失败后自动回退 GBK（兼容 Windows 中文环境直接打包的压缩包）</p>
     */
    public static int countTotalFilesInZip(byte[] data) {
        if (data == null || data.length == 0) {
            return 0;
        }
        try {
            return doCountTotalFilesInZip(data, StandardCharsets.UTF_8);
        } catch (ZipCharsetMismatchException e) {
            log.warn("ZIP条目名非UTF-8编码，尝试按GBK重新统计: {}", e.getMessage());
            try {
                return doCountTotalFilesInZip(data, ZIP_FALLBACK_CHARSET);
            } catch (ZipCharsetMismatchException ex) {
                throw new ServiceException(FmsErrorCode.E70993);
            }
        }
    }

    private static int doCountTotalFilesInZip(byte[] data, Charset charset) {
        int count = 0;
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new ByteArrayInputStream(data)), charset)) {
            ZipEntry entry;
            while ((entry = nextEntry(zis)) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = entry.getName();
                if (isMacJunkFile(entryName)) {
                    continue;
                }

                String ext = getExtension(entryName).toLowerCase();
                if (ARCHIVE_EXTENSIONS.contains(ext)) {
                    byte[] nested = readAllBytes(zis);
                    count += countTotalFilesInZip(nested);
                } else if (INVOICE_EXTENSIONS.contains(ext)) {
                    count++;
                }
            }
        } catch (IOException e) {
            log.error("统计ZIP文件数失败", e);
        }
        return count;
    }

    // ==================== 递归解压（核心） ====================

    /**
     * 递归解压 ZIP，条目名编码先按 UTF-8 尝试，失败后自动回退 GBK
     */
    private static ZipParseResult extractZip(byte[] zipBytes, int nestLevel, String parentFormat) {
        if (nestLevel > MAX_ZIP_NEST_LEVEL) {
            throw new ServiceException(FmsErrorCode.E70952);
        }

        try {
            return doExtractZip(zipBytes, nestLevel, parentFormat, StandardCharsets.UTF_8);
        } catch (ZipCharsetMismatchException e) {
            log.warn("ZIP条目名非UTF-8编码，尝试按GBK重新解压: {}", e.getMessage());
            try {
                return doExtractZip(zipBytes, nestLevel, parentFormat, ZIP_FALLBACK_CHARSET);
            } catch (ZipCharsetMismatchException ex) {
                throw new ServiceException(FmsErrorCode.E70993);
            }
        }
    }

    private static ZipParseResult doExtractZip(byte[] zipBytes, int nestLevel, String parentFormat, Charset charset) {
        ZipParseResult result = new ZipParseResult();
        result.setDetectedFormat(parentFormat);
        Map<String, List<AttachmentInfo>> attachments = new LinkedHashMap<>();

        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new ByteArrayInputStream(zipBytes)), charset)) {
            ZipEntry entry;
            while ((entry = nextEntry(zis)) != null) {
                if (entry.isDirectory()) {
                    continue;
                }

                String entryName = Paths.get(entry.getName()).getFileName().toString();
                if (isMacJunkFile(entryName)) {
                    continue;
                }

                String ext = getExtension(entryName).toLowerCase();
                if (!INVOICE_EXTENSIONS.contains(ext) && !ARCHIVE_EXTENSIONS.contains(ext)) {
                    log.warn("ZIP内发现不支持的文件类型，已跳过: {}", entryName);
                    continue;
                }

                byte[] content = readAllBytes(zis);

                // 大小校验：区分ZIP和发票文件
                if (ARCHIVE_EXTENSIONS.contains(ext)) {
                    if (content.length > MAX_ZIP_FILE_SIZE) {
                        throw new ServiceException(FmsErrorCode.E70954, entryName);
                    }
                } else {
                    if (content.length > MAX_INVOICE_FILE_SIZE) {
                        throw new ServiceException(FmsErrorCode.E70954, entryName);
                    }
                }

                if (ARCHIVE_EXTENSIONS.contains(ext)) {
                    if (nestLevel >= MAX_ZIP_NEST_LEVEL) {
                        throw new ServiceException(FmsErrorCode.E70952);
                    }
                    ZipParseResult nested = extractZip(content, nestLevel + 1, result.getDetectedFormat());
                    if (result.getDetectedFormat() == null) {
                        result.setDetectedFormat(nested.getDetectedFormat());
                    } else if (nested.getDetectedFormat() != null && !result.getDetectedFormat().equals(nested.getDetectedFormat())) {
                        throw new ServiceException(FmsErrorCode.E70953);
                    }
                    // 合并嵌套结果
                    mergeAttachmentMaps(attachments, nested.getAttachments());
                } else {
                    if (result.getDetectedFormat() == null) {
                        result.setDetectedFormat(ext);
                    } else if (!result.getDetectedFormat().equals(ext)) {
                        throw new ServiceException(FmsErrorCode.E70953);
                    }
                    AttachmentInfo entryInfo = buildAttachmentInfo(null, entryName, content);
                    for (String invoiceNo : extractInvoiceNoCandidates(entryName)) {
                        addAttachment(attachments, invoiceNo.toLowerCase(), entryInfo);
                    }
                }
            }
        } catch (IOException e) {
            log.error("ZIP解压失败: {}", e.getMessage(), e);
            throw new ServiceException(FmsErrorCode.E70955, e.getMessage());
        }

        result.setAttachments(attachments);
        return result;
    }

    // ==================== 附件操作工具方法 ====================

    /**
     * 向Map中添加附件（支持一对多，自动创建List）
     */
    private static void addAttachment(Map<String, List<AttachmentInfo>> map, String invoiceNo, AttachmentInfo info) {
        map.computeIfAbsent(invoiceNo, k -> new ArrayList<>()).add(info);
    }

    /**
     * 合并两个附件Map（相同发票号码的附件合并到同一列表）
     */
    private static void mergeAttachmentMaps(Map<String, List<AttachmentInfo>> target,
                                            Map<String, List<AttachmentInfo>> source) {
        source.forEach((invoiceNo, infos) ->
                target.computeIfAbsent(invoiceNo, k -> new ArrayList<>()).addAll(infos)
        );
    }

    private static AttachmentInfo buildAttachmentInfo(Long fileId, String originalFilename, byte[] content) {
        String md5 = calculateMd5(content);
        MultipartFile tempFile = createTempFile(content, originalFilename);
        return new AttachmentInfo(fileId, originalFilename, md5, content, tempFile);
    }

    private static String calculateMd5(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(content);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            log.error("MD5计算失败", e);
            throw new ServiceException(FmsErrorCode.E70982);
        }
    }

    private static MultipartFile createTempFile(byte[] content, String originalFilename) {
        return new ByteArrayMultipartFile(content, originalFilename);
    }

    private static boolean isMacJunkFile(String entryName) {
        return entryName.contains("__MACOSX")
                || entryName.startsWith(".")
                || entryName.contains("/.")
                || entryName.endsWith(".DS_Store");
    }

    private static String getExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    /**
     * 从附件文件名提取发票号码候选键：
     * <p>除文件名本身（去掉扩展名）外，同时提取文件名中所有长度达到{@link #MIN_INVOICE_NO_DIGITS}位的
     * 连续数字段作为发票号码候选，以兼容 前缀_发票号码、前缀-发票号码、前缀发票号码 等各类命名变体；
     * 同一附件会挂载到全部候选键下，导入时按Excel发票号码精确命中</p>
     */
    private static List<String> extractInvoiceNoCandidates(String filename) {
        String name = Paths.get(filename).getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        List<String> candidates = new ArrayList<>();
        candidates.add(base);
        Matcher matcher = CONTINUOUS_DIGITS_PATTERN.matcher(base);
        while (matcher.find()) {
            String digits = matcher.group();
            if (!candidates.contains(digits)) {
                candidates.add(digits);
            }
        }
        return candidates;
    }

    private static byte[] readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        while ((len = is.read(buffer)) > 0) {
            baos.write(buffer, 0, len);
        }
        return baos.toByteArray();
    }

    // ==================== ZIP条目名编码兼容 ====================

    /**
     * 读取下一个ZIP条目；条目名无法按当前字符集解码时抛 {@link ZipCharsetMismatchException}，由上层换GBK重试。
     * <p>JDK在条目名含非法UTF-8字节时抛 IllegalArgumentException: malformed input，
     * 该异常属于RuntimeException，原有 catch(IOException) 捕获不到，会直接冒泡成500服务异常</p>
     */
    private static ZipEntry nextEntry(ZipInputStream zis) throws IOException {
        try {
            return zis.getNextEntry();
        } catch (IllegalArgumentException e) {
            throw new ZipCharsetMismatchException(e);
        }
    }

    /**
     * ZIP条目名编码与当前字符集不匹配的信号异常，仅供内部 UTF-8→GBK 重试使用，不对外抛出
     */
    private static final class ZipCharsetMismatchException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        ZipCharsetMismatchException(Throwable cause) {
            super(cause.getMessage(), cause);
        }
    }

    // ==================== 内部类 ====================

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AttachmentInfo {
        private Long fileId;
        private String fileName;    // 原始文件名
        private String md5Code;     // 文件MD5值（32位小写）
        private byte[] content;     // 文件内容字节数组
        private MultipartFile tempFile;      // 临时文件对象（JVM退出时自动删除）
    }

    @Data
    private static class ZipParseResult {
        private Map<String, List<AttachmentInfo>> attachments = new LinkedHashMap<>();
        private String detectedFormat;
    }
}
