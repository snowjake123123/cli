package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrGradeLevelChangeMapper;
import com.huake.erp.hr.entity.HrGradeArchiveLevel;
import com.huake.erp.hr.entity.HrGradeLevelChange;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 职级变更表 服务实现类
 *
 * @author lwk
 * @since 2026-07-15
 */
@Service
public class HrGradeLevelChangeService extends ServiceImpl<HrGradeLevelChangeMapper, HrGradeLevelChange> {

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    /**
     * 保存职级变更记录
     *
     * @param archiveId  档案ID
     * @param isDefault  是否初始职级 1是 0否
     * @param changeType 变更类型：1-晋升，2-降级，3-平调，null-初始职级
     * @param sortOrder  排序值
     * @param user       当前用户
     */
    public void saveChange(Long archiveId, Long levelId, Long archiveLevelId, Date effectiveDate,
                           Integer isDefault, Integer changeType, Integer sortOrder, SecurityUserInfo user) {
        HrGradeArchiveLevelVo vo = hrGradeLevelService.getArchiveLevelVoByLevelId(levelId);
        HrGradeLevelChange change = new HrGradeLevelChange();
        change.setId(IdWorker.getId());
        change.setArchiveId(archiveId);
        change.setArchiveLevelId(archiveLevelId);
        change.setLevelName(vo.getLevelName());
        change.setLevelFullMark(vo.getLevelFullMark());
        change.setChannelCategory(vo.getChannelCategory());
        change.setIsDefault(isDefault);
        change.setChangeType(changeType);
        change.setSortOrder(sortOrder);
        change.setOrgId(user.getOrgId());
        change.setTenantId(user.getTenantId());
        change.setOperateTime(effectiveDate);
        change.setCreateBy(user.getUserId());
        change.setCreateTime(new Date());
        change.setUpdateBy(user.getUserId());
        change.setUpdateTime(new Date());
        save(change);
    }

    /**
     * 批量保存职级变更记录
     *
     * @param archiveId  档案ID
     * @param isDefault  是否初始职级 1是 0否
     * @param changeType 变更类型：1-晋升，2-降级，3-平调，null-初始职级
     * @param user       当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveBatchChanges(Long archiveId, List<HrGradeArchiveLevel> entityList, Integer isDefault, Integer changeType, SecurityUserInfo user) {
        if (CollUtil.isEmpty(entityList)) {
            return;
        }
        for (HrGradeArchiveLevel vo : entityList) {
            saveChange(archiveId, vo.getLevelId(), vo.getId(), vo.getEffectiveDate(), isDefault, changeType, vo.getSortOrder(), user);
        }
    }

    /**
     * 保存职级变更记录
     *
     * @param archiveId 职级档案id
     * @param level     档案职级
     */
    public void updateChange(Long archiveId, HrGradeArchiveLevelVo level, SecurityUserInfo user) {
        HrGradeArchiveLevelVo vo = hrGradeLevelService.getArchiveLevelVoByLevelId(level.getLevelId());
        baseMapper.update(new LambdaUpdateWrapper<HrGradeLevelChange>()
                .eq(HrGradeLevelChange::getArchiveId, archiveId)
                .eq(HrGradeLevelChange::getArchiveLevelId, level.getId())
                .eq(HrGradeLevelChange::getSortOrder, level.getSortOrder())
                .set(HrGradeLevelChange::getLevelName, vo.getLevelName())
                .set(HrGradeLevelChange::getLevelFullMark, vo.getLevelFullMark())
                .set(HrGradeLevelChange::getChannelCategory, vo.getChannelCategory())
                .set(HrGradeLevelChange::getOperateTime, level.getEffectiveDate())
                .set(HrGradeLevelChange::getUpdateBy, user.getUserId())
                .set(HrGradeLevelChange::getUpdateTime, new Date()));
    }
}
