package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskStateLogMapper;
import com.huake.erp.co.entity.CoTaskStateLog;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 任务状态修改日志表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoTaskStateLogService extends ServiceImpl<CoTaskStateLogMapper, CoTaskStateLog> {


    public void deleteByTaskIds(List<Long> taskIds, Long orgId) {
        this.baseMapper.deleteByTaskIds(taskIds, orgId);
    }

    public int saveTaskStateLog(CoTaskStateLog coTaskStateLog) {
        return baseMapper.insert(coTaskStateLog);
    }

    public int updateTaskStateLog(CoTaskStateLog coTaskStateLog) {
        return baseMapper.updateById(coTaskStateLog);
    }
}
