package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.mail.dao.MailContentMapper;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailContentStorageTypeEnum;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.resp.SysObjFileRelVo;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;


/**
 * 邮件正文
 *
 * @author xiaokang
 * @since 2024-01-24
 */
@Slf4j
@Service
public class MailContentService extends ServiceImpl<MailContentMapper, MailContent> {


    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private MailContentOssService mailContentOssService;


    /**
     * 查询邮件内容（智能读取：从 DB 或 OSS）
     *
     * @param mailId 邮件id
     */
    public MailContent getMailContentByMaiId(Long mailId) {
        MailContent mailContent = baseMapper.selectById(mailId);
        if (mailContent == null) {
            return null;
        }
        // 如果是 OSS 存储，需要从 OSS 下载正文
        if (MailContentStorageTypeEnum.OSS.equals(mailContent.getStorageType())) {
            String content = mailContentOssService.downloadContent(mailContent.getOssPath());
            mailContent.setContent(content);
        }
        return mailContent;
    }

    /**
     * 批量查询邮件内容（智能读取：从 DB 或 OSS）
     * 使用批量下载接口提升 OSS 读取性能
     */
    public List<MailContent> selectByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return Lists.newArrayList();
        }
        List<MailContent> contents = baseMapper.selectByMailIds(mailIds);

        // 收集需要从 OSS 下载的路径
        List<String> ossPaths = contents.stream()
                .filter(c -> MailContentStorageTypeEnum.OSS.equals(c.getStorageType()))
                .map(MailContent::getOssPath)
                .filter(CharSequenceUtil::isNotBlank)
                .toList();

        if (CollUtil.isNotEmpty(ossPaths)) {
            // 批量下载 OSS 内容
            Map<String, String> contentMap = mailContentOssService.batchDownloadContent(ossPaths);

            // 填充正文内容
            for (MailContent content : contents) {
                if (MailContentStorageTypeEnum.OSS.equals(content.getStorageType())) {
                    content.setContent(contentMap.get(content.getOssPath()));
                }
            }
        }
        return contents;
    }

    /**
     * 查询待迁移到OSS的邮件内容（过滤掉账号不存在的邮件）
     *
     * @param batchSize            批次大小
     * @return 待迁移的邮件列表
     */
    public List<MailContent> selectPendingMigrationBatch(Integer batchSize) {
        return baseMapper.selectPendingMigrationBatch(MailContentStorageTypeEnum.DB.getCode(), batchSize);
    }




    /**
     * 重写保存或更新方法，增加对 OSS 存储的处理
     *
     * @param entity 邮件正文实体
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdate(MailContent entity) {
        if (entity == null) {
            return false;
        }

        // 1. 获取旧的 OSS 路径 (如果存在)，用于后续清理
        String oldOssPath = null;
        if (entity.getMailId() != null) {
            MailContent existing = baseMapper.selectById(entity.getMailId());
            if (existing != null && MailContentStorageTypeEnum.OSS.equals(existing.getStorageType())) {
                oldOssPath = existing.getOssPath();
            }
        }

        String content = entity.getContent();

        // 检查是否应该使用 OSS
        if (mailContentOssService.shouldUseOss()) {
            // 上传到 OSS
            String uploadedPath = mailContentOssService.uploadContent(
                    entity.getTenantId(),
                    entity.getOrgId(),
                    entity.getAccountId(),
                    entity.getMailId(),
                    content
            );

            if (uploadedPath != null) {
                // 上传成功，更新存储类型和路径，清空 DB 正文
                entity.setStorageType(MailContentStorageTypeEnum.OSS);
                entity.setOssPath(uploadedPath);
                entity.setContent(null);
            } else {
                // 上传失败，降级到 DB
                entity.setStorageType(MailContentStorageTypeEnum.DB);
                entity.setOssPath(null);
            }
        } else {
            // 不需要 OSS，确保设置为 DB 模式
            entity.setStorageType(MailContentStorageTypeEnum.DB);
            entity.setOssPath(null);
        }

        boolean success = super.saveOrUpdate(entity);

        // 2. 如果保存成功，且存在旧的 OSS 文件需要清理
        if (success && CharSequenceUtil.isNotBlank(oldOssPath)) {
            // 如果新的存储类型是 DB，则删除旧文件
            if (MailContentStorageTypeEnum.DB.equals(entity.getStorageType())) {
                mailContentOssService.batchDeleteContent(List.of(oldOssPath));
            }
        }

        return success;
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveMailContents(Set<MailAllFieldVo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        List<MailContent> mailContents = buildMailContent(mailInfos);

        // 批量处理邮件正文存储分流
        batchProcessMailContentStorage(mailContents);

        baseMapper.saveMailContents(mailContents);
    }

    /**
     * 批量处理邮件正文存储（智能分流）
     * 大正文批量上传到 OSS，小正文保留在 DB
     */
    private void batchProcessMailContentStorage(List<MailContent> mailContents) {
        // 需要上传到 OSS 的正文
        Map<String, String> uploadRequests = new HashMap<>();
        Map<String, Long> mailIdMap = new HashMap<>();
        Map<String, MailContent> ossPathToMailContent = new HashMap<>();

        for (MailContent mailContent : mailContents) {
            String content = mailContent.getContent();

            if (mailContentOssService.shouldUseOss()) {
                // 大正文 -> 准备上传 OSS
                String ossPath = mailContentOssService.generateOssPath(
                        mailContent.getTenantId(),
                        mailContent.getOrgId(),
                        mailContent.getAccountId(),
                        mailContent.getMailId()
                );
                uploadRequests.put(ossPath, content);
                mailIdMap.put(ossPath, mailContent.getMailId());
                ossPathToMailContent.put(ossPath, mailContent);
            } else {
                // 小正文 -> DB
                mailContent.setStorageType(MailContentStorageTypeEnum.DB);
            }
        }

        // 批量上传到 OSS
        if (MapUtil.isNotEmpty(uploadRequests)) {
            Set<String> successPaths = mailContentOssService.batchUploadContent(uploadRequests, mailIdMap);

            // 根据上传结果设置存储类型
            for (Map.Entry<String, MailContent> entry : ossPathToMailContent.entrySet()) {
                String ossPath = entry.getKey();
                MailContent mailContent = entry.getValue();

                if (successPaths.contains(ossPath)) {
                    // 上传成功
                    mailContent.setStorageType(MailContentStorageTypeEnum.OSS);
                    mailContent.setOssPath(ossPath);
                    mailContent.setContent(null);  // 清空 DB 正文
                    log.debug("Content uploaded to OSS, mailId={},",
                            mailContent.getMailId());
                } else {
                    // OSS 上传失败，降级存 DB
                    mailContent.setStorageType(MailContentStorageTypeEnum.DB);
                    log.warn("OSS upload failed, fallback to DB, mailId={}", mailContent.getMailId());
                }
            }
        }
    }

    /**
     * 更新邮件接收内容列表（智能分流：大正文到 OSS，小正文到 DB）
     *
     * @param mailInfos 邮件接收内容列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateMailContents(List<MailAllFieldVo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        List<MailContent> mailContents = buildMailContent(mailInfos);
        if (CollUtil.isEmpty(mailContents)) {
            return;
        }

        // 查询现有记录，获取原有的存储类型信息
        List<Long> mailIds = mailContents.stream().map(MailContent::getMailId).toList();
        List<MailContent> existingContents = baseMapper.selectByMailIds(mailIds);
        Map<Long, MailContent> existingMap = CollUtil.toMap(existingContents, new HashMap<>(), MailContent::getMailId, c -> c);

        // 收集需要删除 OSS 文件的 OSS路径 列表
        List<String> ossPathsToDelete = new ArrayList<>();

        // 批量处理邮件正文存储分流
        batchProcessMailContentStorageForUpdate(mailContents, existingMap, ossPathsToDelete);

        // 更新数据库
        baseMapper.updateMailContents(mailContents);

        // 批量删除旧的 OSS 文件
        if (CollUtil.isNotEmpty(ossPathsToDelete)) {
            mailContentOssService.batchDeleteContent(ossPathsToDelete);
        }

        Long accountId = mailContents.get(0).getAccountId();
        log.info("updateMailContents accountId = {} count = {}", accountId, CollUtil.size(mailContents));
    }

    /**
     * 批量处理邮件正文存储（用于更新场景的智能分流）
     * 大正文批量上传到 OSS，小正文保留在 DB
     * 同时处理存储类型变化时的清理工作
     */
    private void batchProcessMailContentStorageForUpdate(List<MailContent> mailContents,
                                                          Map<Long, MailContent> existingMap,
                                                          List<String> ossPathsToDelete) {
        // 需要上传到 OSS 的正文
        Map<String, String> uploadRequests = new HashMap<>();
        Map<String, Long> mailIdMap = new HashMap<>();
        Map<String, MailContent> ossPathToMailContent = new HashMap<>();

        for (MailContent mailContent : mailContents) {
            String content = mailContent.getContent();

            MailContent existing = existingMap.get(mailContent.getMailId());

            if (mailContentOssService.shouldUseOss()) {
                // 大正文 -> 准备上传 OSS
                String ossPath = mailContentOssService.generateOssPath(
                        mailContent.getTenantId(),
                        mailContent.getOrgId(),
                        mailContent.getAccountId(),
                        mailContent.getMailId()
                );
                uploadRequests.put(ossPath, content);
                mailIdMap.put(ossPath, mailContent.getMailId());
                ossPathToMailContent.put(ossPath, mailContent);

                // 如果原来也是 OSS 存储但路径不同，需要删除旧文件
                if (existing != null && MailContentStorageTypeEnum.OSS.equals(existing.getStorageType())
                        && CharSequenceUtil.isNotBlank(existing.getOssPath())
                        && !existing.getOssPath().equals(ossPath)) {
                    ossPathsToDelete.add(existing.getOssPath());
                }
            } else {
                // 小正文 -> DB
                mailContent.setStorageType(MailContentStorageTypeEnum.DB);
                mailContent.setOssPath(null);

                // 如果原来是 OSS 存储，需要删除旧文件
                if (existing != null && MailContentStorageTypeEnum.OSS.equals(existing.getStorageType())
                        && CharSequenceUtil.isNotBlank(existing.getOssPath())) {
                    ossPathsToDelete.add(existing.getOssPath());
                }
            }
        }

        // 批量上传到 OSS
        if (MapUtil.isNotEmpty(uploadRequests)) {
            Set<String> successPaths = mailContentOssService.batchUploadContent(uploadRequests, mailIdMap);

            // 根据上传结果设置存储类型
            for (Map.Entry<String, MailContent> entry : ossPathToMailContent.entrySet()) {
                String ossPath = entry.getKey();
                MailContent mailContent = entry.getValue();

                if (successPaths.contains(ossPath)) {
                    // 上传成功
                    mailContent.setStorageType(MailContentStorageTypeEnum.OSS);
                    mailContent.setOssPath(ossPath);
                    mailContent.setContent(null);  // 清空 DB 正文
                    log.debug("Content uploaded to OSS for update, mailId={}",
                            mailContent.getMailId());
                } else {
                    // OSS 上传失败，降级存 DB
                    mailContent.setStorageType(MailContentStorageTypeEnum.DB);
                    mailContent.setOssPath(null);
                    log.warn("OSS upload failed for update, fallback to DB, mailId={}", mailContent.getMailId());
                }
            }
        }
    }


    /**
     * 构建邮件接收内容列表。
     * 该方法会遍历邮件信息列表，对于有CID附件的邮件，会将CID占位符替换为实际的文件路径或名称。
     *
     * @param mailInfos 邮件接收信息列表，包含每封邮件的基本信息和附件信息。
     * @return 邮件接收内容列表，包含了处理后的邮件内容和附件信息。
     */
    public List<MailContent> buildMailContent(Collection<MailAllFieldVo> mailInfos) {
        List<MailContent> mailContents = Lists.newArrayList();
        if (CollUtil.isEmpty(mailInfos)) {
            return mailContents;
        }
        // 过滤出有cid附件的邮件
        List<Long> mailIds = mailInfos.stream().filter(MailAllFieldVo::getHasCidAttachment).map(MailInfo::getMailId).toList();
        if (CollUtil.isNotEmpty(mailIds)) {
            Map<Long, SysObjFileVo> mailFileMap = remoteSysFileService.getFileMapByObjIds(mailIds).getData();
            mailFileMap = MapUtil.emptyIfNull(mailFileMap);
            for (MailAllFieldVo receiveInfo : mailInfos) {
                MailContent receiveContent = BeanUtil.copyProperties(receiveInfo, MailContent.class);
                Map<String, String> cidAttachment = receiveInfo.getCidAttachment();
                if (Boolean.TRUE.equals(receiveInfo.getHasCidAttachment()) && mailFileMap.containsKey(receiveInfo.getMailId())
                        && MapUtil.isNotEmpty(cidAttachment)) {
                    // 替换cid占位符
                    SysObjFileVo fileVo = mailFileMap.get(receiveInfo.getMailId());
                    List<SysObjFileRelVo> files = fileVo.getFiles();
                    Map<String, String> fileNamePathMap = CollUtil.toMap(files, new HashMap<>(), SysFile::getFileRealName, SysFile::getFilePath);
                    replaceSrcCidImg(receiveContent, cidAttachment, fileNamePathMap);
                    replaceSrcFileNameImg(receiveContent, fileNamePathMap);
                }
                mailContents.add(receiveContent);
            }
        } else {
            mailContents = BeanUtil.copyToList(mailInfos, MailContent.class);
        }
        return mailContents;
    }


    /**
     * 替换邮件正文图片格式为 <img src="cid"/>的占位符为文件路径。
     *
     * @param receiveContent  邮件正文
     * @param cidAttachment   CID附件信息
     * @param fileNamePathMap 文件名映射路径
     */
    private static void replaceSrcCidImg(MailContent receiveContent, Map<String, String> cidAttachment, Map<String, String> fileNamePathMap) {
        String contentContent = receiveContent.getContent();
        AtomicReference<String> newContent = new AtomicReference<>(contentContent);
        cidAttachment.forEach((contentId, fileName) -> {
            String content = newContent.get();
            if (CharSequenceUtil.isNotBlank(contentId) && CharSequenceUtil.isNotBlank(content)
                    && CharSequenceUtil.isNotBlank(fileName) && MapUtil.isNotEmpty(fileNamePathMap)) {
                content = content.replace("cid:", "")
                        .replace(contentId, fileNamePathMap.getOrDefault(fileName, ""));
            }
            newContent.set(content);
        });
        receiveContent.setContent(newContent.get());
    }


    /**
     * 替换邮件正文图片格式为 <img src="fileName.jpg"/>的占位符为文件路径。
     *
     * @param receiveContent  邮件正文
     * @param fileNamePathMap 文件名映射路径
     */
    private static void replaceSrcFileNameImg(MailContent receiveContent, Map<String, String> fileNamePathMap) {
        // 原始HTML字符串
        String contentContent = receiveContent.getContent();
        AtomicReference<String> newContent = new AtomicReference<>(contentContent);
        fileNamePathMap.forEach((fileName, filePath) -> {
            String originalHtml = "src=\"" + fileName + "\"";
            String content = newContent.get();
            content = content.replace(originalHtml, "src=\"" + filePath + "\"");
            newContent.set(content);
        });
        receiveContent.setContent(newContent.get());
    }


    /**
     * 物理删除邮件（同时清理 OSS 存储）
     *
     * @param deleteMailIds 删除邮件ids
     */
    public void physicsDelMailsByMailIds(Collection<Long> deleteMailIds) {
        if (CollUtil.isEmpty(deleteMailIds)) {
            return;
        }

        // 先查询需要删除的邮件，获取需要删除 OSS 的 ossPath
        List<MailContent> contents = baseMapper.selectByMailIds(new ArrayList<>(deleteMailIds));
        List<String> ossPaths = contents.stream()
                .filter(c -> MailContentStorageTypeEnum.OSS.equals(c.getStorageType()))
                .map(MailContent::getOssPath)
                .filter(CharSequenceUtil::isNotBlank)
                .distinct()
                .toList();

        // 删除数据库记录
        baseMapper.physicsDelMailsByMailIds(deleteMailIds);

        // 批量删除 OSS 文件
        if (CollUtil.isNotEmpty(ossPaths)) {
            log.info("Batch deleting {} OSS files for deleted mails", ossPaths.size());
            mailContentOssService.batchDeleteContent(ossPaths);
        }
    }
}

