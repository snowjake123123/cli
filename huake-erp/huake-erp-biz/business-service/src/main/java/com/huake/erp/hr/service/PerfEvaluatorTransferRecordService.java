package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.PerfEvaluatorTransferRecordMapper;
import com.huake.erp.hr.entity.PerfEvaluatorTransferRecord;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 绩效评估转交记录表 服务实现类
 *
 * @author heyangyang
 * @since 2025-03-08
 */
@Service
public class PerfEvaluatorTransferRecordService extends ServiceImpl<PerfEvaluatorTransferRecordMapper, PerfEvaluatorTransferRecord> implements IService<PerfEvaluatorTransferRecord> {

    /**
     * 分页获取转交记录
     *
     * @param evaluationId 评估id
     * @return 转交记录
     */
    public BaseResult<List<PerfEvaluatorTransferRecord>> list(Long evaluationId) {
        LambdaQueryWrapper<PerfEvaluatorTransferRecord> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorTransferRecord>()
                .eq(PerfEvaluatorTransferRecord::getEvaluationId, evaluationId)
                .orderByAsc(PerfEvaluatorTransferRecord::getTransferRecordId);
        return BaseResult.ofSuccess(list(queryWrapper));
    }

}
