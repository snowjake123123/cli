package com.huake.erp.file.service;

import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.aliyun.oss.OSSException;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.file.vo.resp.FileHistoryRepairRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 对全库的异常附件逐个预览和修复，保留删除状态，源不可读时记录失败明细。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Slf4j
@Service
public class FileHistoryRepairService {

    @Resource
    private SysFileMapper fileMapper;

    @Resource
    private FileHistoryRepairWriter writer;

    /**
     * 验证源文件后预览或修复；正式执行保留原对象，不恢复已删除文件。
     *
     * @param fileId 后台筛选出的文件 ID
     * @param dryRun 是否仅预览
     * @return 修复状态，失败时包含错误码
     * @throws ServiceException 文件不存在、类型不支持或发生并发修改
     */
    public FileHistoryRepairRespVo repair(Long fileId, boolean dryRun) {
        // 1. 校验文件参数并加锁，保留原始文件状态。
        if (!JHLongUtil.isNotNullOrZero(fileId) || fileId < 0) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        String lockKey = "file:history-repair:" + fileId;
        if (!RedissonUtil.tryLock(lockKey)) {
            throw new ServiceException(FileErrorCode.FILE_REPAIR_CONFLICT);
        }
        log.info("开始历史附件修复，fileId={}，dryRun={}", fileId, dryRun);
        try {
            SysFile source = loadFile(fileId);
            FileHistoryRepairRespVo response = new FileHistoryRepairRespVo();
            response.setFileId(fileId);
            response.setDeleteFlag(source.getDeleteFlag());
            // 2. 仅目录异常时跳过，文件名异常可在原目录内修复。
            if (FileStorageNameUtil.hasInvalidCharacter(directoryOf(source.getFileStoragePath()))) {
                response.setStatus(0);
                log.warn("历史附件原始目录异常，保留原目录并跳过，fileId={}，sourceKey={}",
                        fileId, JSON.toJSONString(source.getFileStoragePath()));
            } else if (!needsRepair(source)) {
                response.setStatus(0);
                response.setFileName(source.getFileRealName());
                response.setFileExt(source.getFileExt());
                response.setFilePath(source.getFilePath());
            } else {
                repairSource(source, dryRun, response);
                if (Integer.valueOf(3).equals(response.getStatus())) {
                    logFailure(source, response);
                }
            }
            log.info("历史附件修复结束，fileId={}，status={}，errorCode={}", fileId, response.getStatus(), response.getErrorCode());
            return response;
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 一次筛选全库中含明确异常字符的 OSS 文件 ID，不因空字段或引用别名入选。
     *
     * @return 包含已删除和未删除文件的候选 ID
     */
    public List<Long> findCandidates() {
        List<Long> fileIds = fileMapper.selectHistoryRepairIds();
        log.info("历史附件全库筛选完成，total={}", fileIds.size());
        return fileIds;
    }

    private SysFile loadFile(Long fileId) {
        SysFile file = fileMapper.selectById(fileId);
        if (file == null || !(Integer.valueOf(0).equals(file.getDeleteFlag()) || Integer.valueOf(1).equals(file.getDeleteFlag()))) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        if (!"OSS".equals(file.getFileSourceType())) {
            throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
        }
        return file;
    }

    private boolean needsRepair(SysFile file) {
        return FileStorageNameUtil.hasInvalidCharacter(file.getFileRealName())
                || FileStorageNameUtil.hasInvalidCharacter(file.getFileStoragePath())
                || FileStorageNameUtil.hasInvalidCharacter(file.getFileExt());
    }

    private void repairSource(SysFile source, boolean dryRun, FileHistoryRepairRespVo response) {
        Path localFile = null;
        boolean sourceRead = false;
        try {
            // 1. 使用数据库原始 Key 读取，绝不猜测或清洗源路径。
            localFile = Files.createTempFile("file-history-repair-", ".tmp");
            OssUtil.downloadHistorySource(source.getFileStoragePath(), localFile);
            sourceRead = true;
            String actualMd5 = DigestUtil.md5Hex(localFile.toFile());
            String storedMd5 = source.getMd5Code();
            if (storedMd5 == null || !(actualMd5.equalsIgnoreCase(storedMd5)
                    || actualMd5.substring(8, 24).equalsIgnoreCase(storedMd5))) {
                throw new ServiceException(FileErrorCode.FILE_REPAIR_CONTENT_MISMATCH);
            }
            SysFile repaired = prepareRepair(source, localFile, actualMd5);
            response.setFileName(repaired.getFileRealName());
            response.setFileExt(repaired.getFileExt());
            response.setStatus(1);
            // 2. 异常 Key 只替换原目录内的文件名，副本验真后才写入数据库。
            if (!dryRun) {
                if (!source.getFileStoragePath().equals(repaired.getFileStoragePath())) {
                    OssUtil.putHistoryRepairObject(source.getFileStoragePath(), repaired.getFileStoragePath(),
                            localFile.toFile(), actualMd5);
                }
                writer.write(source, repaired);
                response.setStatus(2);
                response.setFilePath(repaired.getFilePath());
            }
        } catch (OSSException exception) {
            fail(response, sourceRead ? FileErrorCode.FILE_REPAIR_FAILED : FileErrorCode.FILE_REPAIR_SOURCE_UNREADABLE);
            response.setOssErrorCode(exception.getErrorCode());
            response.setOssRequestId(exception.getRequestId());
            log.warn("历史附件OSS操作失败，fileId={}，code={}，requestId={}", source.getFileId(),
                    exception.getErrorCode(), exception.getRequestId(), exception);
        } catch (ServiceException exception) {
            fail(response, exception.getResultCode());
            log.warn("历史附件修复未写入，fileId={}，code={}", source.getFileId(), response.getErrorCode());
        } catch (Exception exception) {
            fail(response, sourceRead ? FileErrorCode.FILE_REPAIR_FAILED : FileErrorCode.FILE_REPAIR_SOURCE_UNREADABLE);
            log.error("历史附件修复失败，fileId={}", source.getFileId(), exception);
        } finally {
            if (localFile != null) {
                try {
                    Files.deleteIfExists(localFile);
                } catch (IOException exception) {
                    log.warn("历史附件本地临时文件清理失败，fileId={}", source.getFileId(), exception);
                }
            }
        }
    }

    private SysFile prepareRepair(SysFile source, Path localFile, String actualMd5) throws IOException {
        String extension = source.getFileExt();
        // 不以删除乱码后的后缀猜测类型；无法识别的异常格式统一 bin。
        if (extension == null || extension.isBlank() || !extension.matches("[A-Za-z0-9]{1,16}")) {
            try (InputStream input = Files.newInputStream(localFile)) {
                extension = FileTypeUtil.getType(input);
            }
            if (extension == null || !extension.matches("[A-Za-z0-9]{1,16}")) {
                extension = "bin";
            }
        }
        String name = source.getFileRealName();
        if (FileStorageNameUtil.isAbnormal(name)) {
            name = "attachment-" + source.getFileId() + "." + extension;
        }
        SysFile repaired = new SysFile();
        repaired.setFileId(source.getFileId());
        repaired.setFileSourceType("OSS");
        repaired.setFileRealName(FileNameFormatUtil.formatFileName(name));
        repaired.setFileExt(extension);
        repaired.setFileStoragePath(source.getFileStoragePath());
        repaired.setFilePath(source.getFilePath());
        if (FileStorageNameUtil.hasInvalidCharacter(source.getFileStoragePath())) {
            String targetKey = directoryOf(source.getFileStoragePath()) + source.getFileId() + "_" + actualMd5 + "." + extension;
            repaired.setFileStoragePath(targetKey);
            repaired.setFilePath(OssUtil.getOssFilePath(targetKey));
        }
        return repaired;
    }

    /**
     * OSS 仅以斜杠分隔目录，原样保留前缀，禁止按本地路径规则归一化。
     */
    private String directoryOf(String key) {
        return key == null ? "" : key.substring(0, key.lastIndexOf('/') + 1);
    }

    /**
     * 无法处理时仅记录应用日志并保留原文件数据，原始 Key 中的控制字符使用 JSON 转义。
     */
    private void logFailure(SysFile source, FileHistoryRepairRespVo response) {
        log.warn("历史附件无法修复，保留原数据，fileId={}，deleteFlag={}，deleteTime={}，sourceKey={}，md5={}，errorCode={}，ossErrorCode={}，requestId={}",
                source.getFileId(), source.getDeleteFlag(),
                source.getDeleteTime(), JSON.toJSONString(source.getFileStoragePath()), source.getMd5Code(),
                response.getErrorCode(), response.getOssErrorCode(), response.getOssRequestId());
    }

    private void fail(FileHistoryRepairRespVo response, IResultCode error) {
        response.setStatus(3);
        response.setErrorCode(error.getCode());
        response.setFilePath(null);
    }
}
