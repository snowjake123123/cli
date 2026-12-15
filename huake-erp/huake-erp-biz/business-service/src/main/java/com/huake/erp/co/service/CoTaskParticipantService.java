package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskParticipantMapper;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;


/**
 * 任务参与人关联表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoTaskParticipantService extends ServiceImpl<CoTaskParticipantMapper, CoTaskParticipant> {

    /**
     * 查询任务参与人列表
     *
     * @param taskIds 任务id列表
     * @return {@link List }<{@link CoTaskParticipant }>
     */
    public List<CoTaskParticipant> selectListByTaskIds(List<Long> taskIds, Integer type, Long orgId) {
        return baseMapper.selectListByTaskIds(taskIds, type, orgId);
    }

    /**
     * 保存关联人员信息
     *
     * @param coTaskParticipants 任务编辑对象
     * @param user               用户信息
     */
    public void saveParticipant(List<CoTaskParticipant> coTaskParticipants, Long taskId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(coTaskParticipants)) {
            return;
        }
        // 保存关联参与人信息
        for (CoTaskParticipant participant : coTaskParticipants) {
            participant.setId(IdWorker.getId());
            participant.setTaskId(taskId);
            if (Objects.isNull(participant.getIsRead())) {
                participant.setIsRead(false);
            }
            participant.setOrgId(user.getOrgId());
            participant.setTenantId(user.getTenantId());
        }
        baseMapper.saveBatchSql(coTaskParticipants);
    }

    public void deleteByTaskIds(List<Long> taskIds, Long orgId) {
        baseMapper.deleteByTaskIds(taskIds, orgId);
    }
}
