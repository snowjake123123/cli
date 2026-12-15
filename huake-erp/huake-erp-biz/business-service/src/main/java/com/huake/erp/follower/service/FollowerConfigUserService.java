package com.huake.erp.follower.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.follower.dao.FollowerConfigUserMapper;
import com.huake.erp.follower.entity.FollowerConfigUser;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 跟单人员清单服务
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerConfigUserService extends ServiceImpl<FollowerConfigUserMapper, FollowerConfigUser> {

    /**
     * 根据配置ID查询人员列表
     *
     * @param configId 配置ID
     * @return 人员列表
     */
    public List<FollowerConfigUser> getUsersByConfigId(Long configId) {
        return baseMapper.selectByConfigId(configId);
    }

    /**
     * 保存人员清单
     *
     * @param configId 配置ID
     * @param userIds  用户ID列表
     * @param user     当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveUsers(Long configId, List<Long> userIds, SecurityUserInfo user) {
        // 先删除旧数据
        baseMapper.deleteByConfigId(configId);

        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        // 批量插入新数据
        List<FollowerConfigUser> list = new ArrayList<>();
        int sortOrder = 0;
        for (Long userId : userIds) {
            FollowerConfigUser entity = new FollowerConfigUser();
            entity.setConfigId(configId);
            entity.setUserId(userId);
            entity.setSortOrder(sortOrder++);
            entity.setOrgId(user.getOrgId());
            entity.setTenantId(user.getTenantId());
            entity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            entity.setCreateBy(user.getUserId());
            entity.setCreateTime(new Date());
            entity.setUpdateBy(user.getUserId());
            entity.setUpdateTime(new Date());
            list.add(entity);
        }

        if (!list.isEmpty()) {
            baseMapper.batchInsert(list);
        }
    }

    /**
     * 根据配置ID删除
     *
     * @param configId 配置ID
     */
    public void deleteByConfigId(Long configId) {
        baseMapper.deleteByConfigId(configId);
    }
}
