package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysScheduleUser;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysScheduleUserMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 日程参与人关联表(SysScheduleUser)表服务实现类
 *
 * @author sunxk
 * @since 2023-08-01
 */
@Service
public class SysScheduleUserService extends ServiceImpl<SysScheduleUserMapper, SysScheduleUser> {


    /**
     * 保存日程参与人关联信息
     *
     * @param scheduleId 日程id
     * @param userIds    参与人ids
     */
    public void saveScheduleUserRel(Long scheduleId, Set<UserIdName> userIds, SecurityUserInfo userInfo) {
        saveScheduleUserRel(scheduleId, userIds, userInfo, Map.of());
    }

    /**
     * 保存日程参与人，并保留编辑前仍在名单中的完成状态。
     *
     * @param scheduleId 日程 ID
     * @param userIds 参与人
     * @param userInfo 当前用户
     * @param existingStatuses 编辑前人员的完成状态
     */
    public void saveScheduleUserRel(Long scheduleId, Set<UserIdName> userIds, SecurityUserInfo userInfo,
                                    Map<Long, Integer> existingStatuses) {
        List<SysScheduleUser> scheduleUsers = new ArrayList<>();
        Long tenantId = userInfo.getTenantId();
        for (UserIdName idName : userIds) {
            SysScheduleUser scheduleUser = new SysScheduleUser();
            scheduleUser.setScheduleId(scheduleId);
            scheduleUser.setUserId(idName.getUserId());
            scheduleUser.setUserName(idName.getRealName());
            scheduleUser.setTenantId(tenantId);
            scheduleUser.setUserScheduleStatus(existingStatuses.getOrDefault(idName.getUserId(), 0));
            scheduleUsers.add(scheduleUser);
        }
        super.saveBatch(scheduleUsers);
    }

    /**
     * 删除日程参与人关联信息
     *
     * @param scheduleIds 日程ids
     */
    public void deleteScheduleUserRel(List<Long> scheduleIds) {
        if (CollUtil.isEmpty(scheduleIds)) {
            return;
        }
        baseMapper.deleteScheduleUserRel(scheduleIds);
    }

    public void updateExpirationSchedule() {
        baseMapper.updateExpirationSchedule();
    }

    public void updateUserSelfScheduleStatus(List<Long> scheduleIds, Long userId, Boolean flag) {
        if (Boolean.FALSE.equals(flag)) {
            update(new LambdaUpdateWrapper<SysScheduleUser>()
                    .set(SysScheduleUser::getUserScheduleStatus, 1)
                    .in(SysScheduleUser::getScheduleId, scheduleIds)
                    .eq(SysScheduleUser::getUserId, userId));
        } else {
            update(new LambdaUpdateWrapper<SysScheduleUser>()
                    .set(SysScheduleUser::getUserScheduleStatus, 0)
                    .in(SysScheduleUser::getScheduleId, scheduleIds)
                    .eq(SysScheduleUser::getUserId, userId));
        }
    }
}


