package com.huake.erp.schedule.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.schedule.dao.SysScheduleExecuteLogMapper;
import com.huake.erp.schedule.entity.SysScheduleExecuteLog;
import com.huake.erp.model.system.entity.SysScheduleRule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 周期规则服务
 *
 * @author lwk
 * @date 2024/10/07
 */
@Slf4j
@Service
public class SysScheduleExecuteLogService extends ServiceImpl<SysScheduleExecuteLogMapper, SysScheduleExecuteLog> {


    /**
     * 统计周期规则执行次数
     *
     * @param scheduleIds 周期规则id集合
     * @return {@link BaseResult }<{@link SysScheduleRule }>
     */
    public Map<Long, Map<Long, Long>> selectLimitedCount(List<Long> scheduleIds) {
        if (CollUtil.isEmpty(scheduleIds)) {
            return new HashMap<>();
        }
        return baseMapper.selectLimitedCount(scheduleIds);
    }
}




