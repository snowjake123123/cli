package com.huake.erp.file.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.dao.SysFileRelatedMapper;
import com.huake.erp.file.util.FileByteSizeConvert;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.constants.PrivateFilePaths;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 附件关联信息表(SysFileRelated)表服务实现类
 *
 * @author sunxk
 * @since 2023-11-20
 */
@Service
public class SysFileRelatedService extends ServiceImpl<SysFileRelatedMapper, SysFileRelated> {

    @Resource
    private SysFileRelatedMapper fileRelatedMapper;
    @Resource
    private PrivateFileGuard privateFileGuard;


    /**
     * 根据文件id、objType、objId删除文件关联记录
     *
     * @param fileIds 文件ID集合
     * @param objId   业务id
     * @param objType 业务类型
     */
    public void deleteRelatedByIds(Collection<Long> fileIds, Long objId, Integer objType) {
        if (CollUtil.isEmpty(fileIds) || Objects.isNull(objId) || Objects.isNull(objType)) {
            return;
        }
        privateFileGuard.rejectType(objType);
        // 删除文件关联记录
        fileRelatedMapper.deleteRelatedByFileIdsAndObj(fileIds, objId, objType);
    }


    /**
     * 根据文件relateIds删除文件关联记录
     *
     * @param relateIds 文件关联ID集合
     */
    public void deleteRelatedByRelateIds(Collection<Long> relateIds) {
        if (CollUtil.isEmpty(relateIds)) {
            return;
        }
        privateFileGuard.rejectRelated(relateIds);
        // 删除文件关联记录
        fileRelatedMapper.deleteRelatedByRelateIds(relateIds);
    }


    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds 业务id集合
     */
    public void deleteFileRelatedByObjIds(Collection<Long> objIds) {
        if (CollUtil.isEmpty(objIds)) {
            return;
        }
        // 不分业务类型的删除跳过私有文件的关联（私有读或在私有目录），它们只由所属业务释放
        fileRelatedMapper.deleteFileRelatedByObjIds(objIds, PrivateFilePaths.likePatterns());
    }


    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds 业务id集合
     */
    public void deleteFileRelatedByObjIdsAndObjType(Collection<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds) || Objects.isNull(objType)) {
            return;
        }
        fileRelatedMapper.deleteFileRelatedByObjIdsAndObjType(objIds, objType);
    }


    /**
     * 根据文件关联id集合删除文件关联信息
     *
     * @param relatedIds 文件关联ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelatedByIds(Collection<Long> relatedIds) {
        if (CollUtil.isEmpty(relatedIds)) {
            return;
        }
        privateFileGuard.rejectRelated(relatedIds);
        //删除文件关联数据
        fileRelatedMapper.deleteByIds(relatedIds);
    }

    /**
     * 保存附件和业务关联关系(无需自定义外部文件名称可调用)
     *
     * @param sysFiles 附件
     * @param objType  业务类型
     * @param objId    业务id
     */
    public void saveRelatedWithFile(List<SysFile> sysFiles, Integer objType, Long objId, Long tenantId, Long orgId, Long userId) {
        if (Objects.isNull(objId) || CollUtil.isEmpty(sysFiles) || Objects.isNull(objType)) {
            return;
        }
        List<SysFileRelated> relatedList = Lists.newArrayList();
        for (SysFile sysFile : sysFiles) {
            SysFileRelated fileRelated = new SysFileRelated();
            fileRelated.setObjType(objType);
            fileRelated.setObjId(objId);
            fileRelated.setFileId(sysFile.getFileId());
            fileRelated.setObjFileName(sysFile.getFileRealName());
            fileRelated.setFileName(sysFile.getFileRealName());
            fileRelated.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
            fileRelated.setTenantId(tenantId);
            fileRelated.setOrgId(orgId);
            fileRelated.setCreateTime(new Date());
            fileRelated.setCreateBy(userId);
            relatedList.add(fileRelated);
        }
        saveFileRelated(relatedList);
    }

    /**
     * 附件和业务关联(增加外部文件名称)
     *
     * @param fileRelateds 文件id加文件外部文件名称对象
     * @param objType      业务类型
     * @param objId        业务id
     */
    public void saveFileRelated(List<SysFileRelated> fileRelateds, Integer objType, Long objId) {
        if (Objects.isNull(objId) || CollUtil.isEmpty(fileRelateds) || Objects.isNull(objType)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFileRelated> relatedList = Lists.newArrayList();
        Set<Long> fileIdSet = fileRelateds.stream().map(SysFileRelated::getFileId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> fileMap = this.getFileIdToName(fileIdSet);
        for (SysFileRelated related : fileRelateds) {
            SysFileRelated fileRelated = new SysFileRelated();
            BeanUtil.copyProperties(related, fileRelated);
            fileRelated.setObjType(objType);
            fileRelated.setObjId(objId);
            fileRelated.setFileId(related.getFileId());
            // 设置文件上传名称
            fileRelated.setFileName(fileRelated.getFileRealName());
            if (CharSequenceUtil.isNotBlank(related.getObjFileName())) {
                fileRelated.setObjFileName(related.getObjFileName());
            } else {
                fileRelated.setObjFileName(fileMap.get(related.getFileId()));
            }
            fileRelated.setTenantId(user.getTenantId());
            fileRelated.setOrgId(user.getOrgId());
            fileRelated.setCreateTime(new Date());
            if (Objects.nonNull(related.getCreateTime())) {
                fileRelated.setCreateTime(related.getCreateTime());
            }
            fileRelated.setCreateBy(user.getUserId());
            relatedList.add(fileRelated);
        }
        saveFileRelated(relatedList);
    }

    public void saveFileRelated(List<SysFileRelated> fileRelatedList) {
        if (CollUtil.isEmpty(fileRelatedList)) {
            return;
        }
        // 通用关联入口：私有读文件只由所属业务经 ServerFileService 关联
        privateFileGuard.rejectRelations(fileRelatedList);
        for (SysFileRelated item : fileRelatedList) {
            if (item.getRelatedId() == null) {
                item.setRelatedId(IdWorker.getId());
            }
        }
        fileRelatedMapper.insertBatch(fileRelatedList);
    }

    /**
     * 根据文件id集合获取文件id和real_name映射关系
     *
     * @param fileIds 文件id集合
     */
    private Map<Long, String> getFileIdToName(Set<Long> fileIds) {
        Map<Long, String> result = new HashMap<>();
        List<SysFile> files = fileRelatedMapper.listFileByIds(fileIds);
        if (CollUtil.isNotEmpty(files)) {
            files.forEach(file -> result.put(file.getFileId(), file.getFileRealName()));
        }
        return result;
    }


    public List<SysObjFileVo> getFileRelatedByObjIds(List<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds)) {
            return Lists.newArrayList();
        }
        return fileRelatedMapper.getFileRelatedByObjIds(objIds, objType);
    }


    /**
     * 通过业务id和业务类型查询关联的文件信息
     *
     * @param objId   业务id
     * @param objType 业务类型
     * @return 文件信息
     */
    public List<SysFile> queryFilesByObjIdAndType(Long objId, Integer objType) {
        return fileRelatedMapper.queryFilesByObjIdAndType(objId, objType);
    }


    /**
     * 根据
     *
     * @param related
     */
    public void updateMainFile(SysFileRelated related) {
        this.update(new LambdaUpdateWrapper<SysFileRelated>()
                .set(SysFileRelated::getIsMain, FileMainImgEnum.NOT_FILE_MAIN.getValue())
                .eq(SysFileRelated::getObjId, related.getObjId()));
    }


    /**
     * 通过关联id批量查询关联的文件信息
     *
     * @param relatedIds 关联id集合
     * @return 文件对象集合
     */
    public Map<Long, SysFileRelated> getFileRelatedIdMap(Collection<Long> relatedIds) {
        Map<Long, SysFileRelated> resultMap = MapUtil.newHashMap();
        if (CollUtil.isEmpty(relatedIds)) {
            return resultMap;
        }
        return fileRelatedMapper.getFileRelatedIdMap(relatedIds);
    }


    /**
     * 查询文件关联记录
     *
     * @param relatedId 关联id
     * @return #{@link SysFileRelated}
     */
    public SysFileRelated getFileRelatedById(Long relatedId) {
        return fileRelatedMapper.getFileRelatedById(relatedId);
    }


    /**
     * 通过objId+objType 查询附件关联relatedId信息
     *
     * @param objIds  关联业务ids
     * @param objType 对象类型
     * @return 实例对象
     */
    public List<Long> listRelatedIdsByObjIdsAndObjType(List<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds)) {
            return Lists.newArrayList();
        }
        return fileRelatedMapper.listRelatedIdsByObjIdsAndObjType(objIds, objType);
    }

    public BaseResult<Object> dealHistoryFileRelatedBytes() {
        // 查询中间表为0的文件
        List<SysFileRelated> fileIds = fileRelatedMapper.selectFileBytes0();
        if (CollUtil.isNotEmpty(fileIds)) {
            fileIds.forEach(file -> file.setFileBytes(FileByteSizeConvert.parse(file.getFileSize())));
            List<List<SysFileRelated>> partition = ListUtil.partition(fileIds, NumberConstants.ONE_THOUSAND);
            partition.forEach(fileRelatedMapper::updateBatchFileBytes);
        }
        return BaseResult.ofSuccess();

    }

    public void updateDuplicateFileId(Long existFileId, List<Long> removeFileIds) {
        if (CollUtil.isEmpty(removeFileIds)) {
            return;
        }
        fileRelatedMapper.updateFileId(existFileId, removeFileIds);
    }

    /**
     * 业务对象关联着的某个有效文件。
     *
     * @param objType 业务类型
     * @param objId   业务对象
     * @param fileId  文件
     * @return 文件（fileBytes 为关联行记录的真实字节数），没有返回 null
     */
    public SysFile getRelatedFile(Integer objType, Long objId, Long fileId) {
        return fileRelatedMapper.selectRelatedFile(objType, objId, fileId);
    }

    /**
     * 一批业务对象关联着的有效文件。
     *
     * @param objType 业务类型
     * @param objIds  业务对象
     * @return 关联（只有 objId、fileId）
     */
    public List<SysFileRelated> getLiveRelations(Integer objType, Collection<Long> objIds) {
        return CollUtil.isEmpty(objIds) ? List.of() : fileRelatedMapper.selectLiveRelations(objType, objIds);
    }

    /**
     * 根据文件ID集合查询仍有关联记录的文件ID（加锁读，须在事务里、已锁住这些文件后调用）
     *
     * @param fileIds 文件ID集合
     * @return 仍有关联记录的文件ID集合
     */
    public Set<Long> getFileIdsWithRelated(Collection<Long> fileIds) {
        if (CollUtil.isEmpty(fileIds)) {
            return new HashSet<>();
        }
        return new HashSet<>(fileRelatedMapper.referencedFileIds(fileIds));
    }
}

