package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.file.api.dto.OssUploadItem;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;


/**
 * 邮件正文 OSS 存储服务
 * 负责大正文的 OSS 上传、下载、删除，支持 GZIP 压缩
 *
 * @author 杨海生
 * @since 2026-01-21
 */
@Slf4j
@Service
public class MailContentOssService {

    /**
     * 是否启用 GZIP 压缩
     */
    @Value("${mail.content.compression-enabled:true}")
    private boolean compressionEnabled;
    /**
     * 是否启用 OSS 存储
     */
    @Value("${mail.content.oss-enabled:true}")
    private boolean ossEnabled;
    @Resource
    private RemoteSysFileService remoteSysFileService;

    /**
     * 判断是否应该使用 OSS 存储
     *
     * @return true=使用OSS存储, false=使用DB存储
     */
    public boolean shouldUseOss() {
        return ossEnabled;
    }

    /**
     * 生成 OSS 存储路径
     *
     * @param tenantId  租户ID
     * @param orgId     组织ID
     * @param accountId 邮箱账号
     * @param mailId    邮件ID
     * @return OSS 路径
     */
    public String generateOssPath(Long tenantId, Long orgId, Long accountId, Long mailId) {
        String extension = compressionEnabled ? ".html.gz" : ".html";
        return String.format("%d/%d/MAIL/%s/content/%d%s",
                tenantId, orgId, accountId, mailId, extension);
    }

    /**
     * 上传正文到 OSS（支持 GZIP 压缩）
     * <p>
     * 当前返回路径表示成功，返回 null 表示失败降级到 DB 存储
     *
     * @param tenantId  租户ID
     * @param orgId     组织ID
     * @param accountId 邮箱账号
     * @param mailId    邮件ID
     * @param content   正文内容
     * @return OSS 对象路径，null 表示上传失败
     */
    public String uploadContent(Long tenantId, Long orgId, Long accountId, Long mailId, String content) {
        String ossPath = generateOssPath(tenantId, orgId, accountId, mailId);

        try {
            byte[] contentBytes;
            int originalSize = content.getBytes(StandardCharsets.UTF_8).length;

            if (compressionEnabled) {
                // GZIP 压缩
                contentBytes = gzipCompress(content);
                log.info("Content compressed, mailId={}, original={}KB, compressed={}KB, ratio={}%",
                        mailId,
                        originalSize / 1024,
                        contentBytes.length / 1024,
                        originalSize > 0 ? (100 - (contentBytes.length * 100 / originalSize)) : 0);
            } else {
                contentBytes = content.getBytes(StandardCharsets.UTF_8);
            }

            // 单个上传使用批量接口
            OssUploadItem item = new OssUploadItem();
            item.setOssPath(ossPath);
            item.setContentBase64(Base64.getEncoder().encodeToString(contentBytes));
            item.setContentType(compressionEnabled ? "application/gzip" : "text/html; charset=UTF-8");
            item.setObjId(mailId);

            BaseResult<Map<String, Boolean>> result = remoteSysFileService.batchUploadToOss(List.of(item));
            if (result != null && result.isSuccess() && result.getData() != null) {
                Boolean success = result.getData().get(ossPath);
                if (Boolean.TRUE.equals(success)) {
                    log.info("Content uploaded to OSS, mailId={}, path={}, size={}bytes",
                            mailId, ossPath, contentBytes.length);
                    return ossPath;
                }
            }

            log.warn("OSS upload failed, mailId={}", mailId);
            return null;

        } catch (Exception e) {
            log.error("Failed to upload content to OSS, mailId={}", mailId, e);
            return null;
        }
    }

    /**
     * 批量上传正文到 OSS
     * 调用 file-service 的批量上传接口，内部使用并行流处理
     *
     * @param uploadRequests 上传请求列表 (ossPath -> content)
     * @param mailIdMap      ossPath -> mailId 的映射
     * @return 上传成功的路径集合
     */
    public Set<String> batchUploadContent(Map<String, String> uploadRequests, Map<String, Long> mailIdMap) {
        if (MapUtil.isEmpty(uploadRequests)) {
            return new HashSet<>();
        }

        try {
            List<OssUploadItem> items = new ArrayList<>();
            String contentType = compressionEnabled ? "application/gzip" : "text/html; charset=UTF-8";

            for (Map.Entry<String, String> entry : uploadRequests.entrySet()) {
                String ossPath = entry.getKey();
                String content = entry.getValue();
                Long mailId = mailIdMap.get(ossPath);

                byte[] contentBytes;
                if (compressionEnabled) {
                    contentBytes = gzipCompress(content);
                } else {
                    contentBytes = content.getBytes(StandardCharsets.UTF_8);
                }

                OssUploadItem item = new OssUploadItem();
                item.setOssPath(ossPath);
                item.setContentBase64(Base64.getEncoder().encodeToString(contentBytes));
                item.setContentType(contentType);
                item.setObjId(mailId);
                items.add(item);
            }

            BaseResult<Map<String, Boolean>> result = remoteSysFileService.batchUploadToOss(items);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                log.error("Batch upload to OSS failed");
                return new HashSet<>();
            }

            Set<String> successPaths = result.getData().entrySet().stream()
                    .filter(e -> Boolean.TRUE.equals(e.getValue()))
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toSet());

            log.info("Batch upload completed, requested={}, success={}", uploadRequests.size(), successPaths.size());
            return successPaths;

        } catch (Exception e) {
            log.error("Batch upload to OSS failed", e);
            return new HashSet<>();
        }
    }

    /**
     * 从 OSS 下载正文（带重试机制，支持 GZIP 解压）
     * 重试 3 次，每次间隔 1 秒
     *
     * @param ossPath OSS 文件路径
     * @return 正文内容，失败返回 null
     */
    public String downloadContent(String ossPath) {
        int maxRetries = 3;
        int retryIntervalMs = 1000;

        for (int i = 0; i < maxRetries; i++) {
            try {
                // 使用现有的文件下载接口
                BaseResult<byte[]> result = remoteSysFileService.getFileInputStream(ossPath);
                if (result == null || !result.isSuccess() || result.getData() == null) {
                    throw new RuntimeException("Failed to download file: " + ossPath);
                }

                byte[] bytes = result.getData();

                // 根据文件后缀判断是否需要解压
                if (ossPath.endsWith(".gz")) {
                    return gzipDecompress(bytes);
                }
                return new String(bytes, StandardCharsets.UTF_8);
            } catch (Exception e) {
                log.warn("Download from OSS failed, attempt {}/{}, path={}", i + 1, maxRetries, ossPath, e);
                if (i < maxRetries - 1) {
                    try {
                        Thread.sleep(retryIntervalMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        log.error("Failed to download content from OSS after {} retries, path={}", maxRetries, ossPath);
        return null;
    }

    /**
     * 批量下载正文内容
     * 调用 file-service 的批量下载接口，内部使用并行流处理
     *
     * @param ossPaths OSS 文件路径列表
     * @return 路径 -> 正文内容 的映射
     */
    public Map<String, String> batchDownloadContent(List<String> ossPaths) {
        if (CollUtil.isEmpty(ossPaths)) {
            return new HashMap<>();
        }

        try {
            BaseResult<Map<String, byte[]>> result = remoteSysFileService.batchGetFileInputStream(ossPaths);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                log.error("Batch download from OSS failed");
                return new HashMap<>();
            }

            Map<String, byte[]> bytesMap = result.getData();
            Map<String, String> contentMap = new HashMap<>();

            for (Map.Entry<String, byte[]> entry : bytesMap.entrySet()) {
                String ossPath = entry.getKey();
                byte[] bytes = entry.getValue();

                if (bytes != null) {
                    try {
                        // 根据文件后缀判断是否需要解压
                        if (ossPath.endsWith(".gz")) {
                            contentMap.put(ossPath, gzipDecompress(bytes));
                        } else {
                            contentMap.put(ossPath, new String(bytes, StandardCharsets.UTF_8));
                        }
                    } catch (IOException e) {
                        log.warn("Failed to decompress content, path={}", ossPath, e);
                    }
                }
            }

            log.info("Batch download completed, requested={}, success={}", ossPaths.size(), contentMap.size());
            return contentMap;
        } catch (Exception e) {
            log.error("Batch download from OSS failed", e);
            return new HashMap<>();
        }
    }

    /**
     * 删除 OSS 中的邮件正文
     *
     * @param ossPath OSS 文件路径
     * @param mailId  邮件ID
     */
    public void deleteContent(String ossPath, Long mailId) {
        if (CharSequenceUtil.isBlank(ossPath) || mailId == null) {
            return;
        }
        try {
            BaseResult<Integer> result = remoteSysFileService.batchDeleteOssFiles(List.of(ossPath));
            if (result != null && result.isSuccess()) {
                log.info("Content deleted from OSS, mailId={}, path={}", mailId, ossPath);
            } else {
                log.warn("Failed to delete content from OSS, mailId={}", mailId);
            }
        } catch (Exception e) {
            log.error("Failed to delete content from OSS, mailId={}", mailId, e);
        }
    }

    /**
     * 批量删除 OSS 中的邮件正文
     *
     * @param ossPaths OSS 路径列表
     */
    public void batchDeleteContent(List<String> ossPaths) {
        if (CollUtil.isEmpty(ossPaths)) {
            return;
        }
        try {
            BaseResult<Integer> result = remoteSysFileService.batchDeleteOssFiles(ossPaths);
            if (result != null && result.isSuccess()) {
                log.info("Batch delete content from OSS success, count={}, deleted={}",
                        ossPaths.size(), result.getData());
            } else {
                log.warn("Batch delete content from OSS failed, count={}", ossPaths.size());
            }
        } catch (Exception e) {
            log.error("Batch delete content from OSS failed, count={}", ossPaths.size(), e);
        }
    }

    /**
     * GZIP 压缩
     */
    private byte[] gzipCompress(String content) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
            gzip.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return bos.toByteArray();
    }

    /**
     * GZIP 解压
     */
    private String gzipDecompress(byte[] compressed) throws IOException {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = gzip.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8);
        }
    }
}
