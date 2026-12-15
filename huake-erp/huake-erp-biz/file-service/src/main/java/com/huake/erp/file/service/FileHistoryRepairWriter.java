package com.huake.erp.file.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.dao.SysFileRelatedMapper;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * OSS 内容验证完成后的历史附件短事务写入，不在数据库事务内访问 OSS。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Slf4j
@Service
public class FileHistoryRepairWriter {

    @Resource
    private SysFileMapper fileMapper;

    @Resource
    private SysFileRelatedMapper relatedMapper;

    /**
     * 重新检查原始快照和删除状态，保留所有业务关联和旧 OSS 对象。
     *
     * @param snapshot OSS 验证前的文件快照
     * @param repaired 已验证的修复结果
     * @throws ServiceException 文件快照发生变化
     */
    @Transactional(rollbackFor = Exception.class)
    public void write(SysFile snapshot, SysFile repaired) {
        String sourceKey = snapshot.getFileStoragePath();
        String targetKey = repaired.getFileStoragePath();
        if (sourceKey == null || targetKey == null
                || !sourceKey.substring(0, sourceKey.lastIndexOf('/') + 1)
                .equals(targetKey.substring(0, targetKey.lastIndexOf('/') + 1))) {
            throw new ServiceException(FileErrorCode.FILE_REPAIR_CONFLICT);
        }
        // 1. 网络操作结束后才加行锁，防止恢复已被并发删除或改名的文件。
        SysFile current = fileMapper.lockHistoryRepairFile(snapshot.getFileId());
        if (!matchesSnapshot(current, snapshot)) {
            throw new ServiceException(FileErrorCode.FILE_REPAIR_CONFLICT);
        }
        List<SysFileRelated> references = relatedMapper.lockHistoryRepairNames(snapshot.getFileId());
        // 2. 仅更新异常名称；正常的业务自定义名称继续保留。
        List<SysFileRelated> changes = new ArrayList<>();
        for (SysFileRelated reference : references) {
            boolean changed = false;
            if (FileStorageNameUtil.hasInvalidCharacter(reference.getFileName())) {
                reference.setFileName(repaired.getFileRealName());
                changed = true;
            }
            String objectName = reference.getObjFileName();
            if (FileStorageNameUtil.hasInvalidCharacter(objectName)) {
                reference.setObjFileName(repaired.getFileRealName());
                changed = true;
            }
            if (changed) {
                changes.add(reference);
            }
        }
        fileMapper.updateHistoryRepairFile(repaired);
        if (!changes.isEmpty()) {
            relatedMapper.updateHistoryRepairNames(changes, snapshot.getFileId());
        }
        log.info("历史附件修复写入完成，fileId={}，Key已修复={}，修复引用名称数={}",
                snapshot.getFileId(), !Objects.equals(sourceKey, targetKey), changes.size());
    }

    private boolean matchesSnapshot(SysFile current, SysFile snapshot) {
        return current != null && Objects.equals(current.getDeleteFlag(), snapshot.getDeleteFlag())
                && (Integer.valueOf(0).equals(current.getDeleteFlag()) || Integer.valueOf(1).equals(current.getDeleteFlag()))
                && "OSS".equals(current.getFileSourceType())
                && Objects.equals(current.getFileStoragePath(), snapshot.getFileStoragePath())
                && Objects.equals(current.getFilePath(), snapshot.getFilePath())
                && Objects.equals(current.getMd5Code(), snapshot.getMd5Code())
                && Objects.equals(current.getFileRealName(), snapshot.getFileRealName())
                && Objects.equals(current.getFileExt(), snapshot.getFileExt())
                && Objects.equals(current.getFileSize(), snapshot.getFileSize())
                && Objects.equals(current.getDeleteTime(), snapshot.getDeleteTime());
    }
}
