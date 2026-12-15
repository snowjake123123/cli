package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoPlanStateLogMapper;
import com.huake.erp.co.entity.CoPlanStateLog;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 计划状态修改日志表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoPlanStateLogService extends ServiceImpl<CoPlanStateLogMapper, CoPlanStateLog> {


    public void deleteByPlanIds(List<Long> planIds, Long orgId) {
        this.baseMapper.deleteByPlanIds(planIds, orgId);
    }

    public int savePlanStateLog(CoPlanStateLog coPlanStateLog) {
        return baseMapper.insert(coPlanStateLog);
    }

    public int updatePlanStateLog(CoPlanStateLog coPlanStateLog) {
        return baseMapper.updateById(coPlanStateLog);
    }
}
