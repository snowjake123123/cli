package com.huake.erp.system.service.rule;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.buildin.MCodeRuleBill;
import com.huake.erp.system.dao.MCodeRuleMapper;
import org.springframework.stereotype.Service;

/**
 * 预置编码规则
 *
 * @author xiaokang
 * @since 2025-06-13
 */
@Service
public class MCodeRuleService extends ServiceImpl<MCodeRuleMapper, MCodeRuleBill> {


    public MCodeRuleBill getByModuleIdAndSysBillId(Long moduleId, Long sysBillId) {
        return baseMapper.getByModuleIdAndSysBillId(moduleId, sysBillId);
    }

}
