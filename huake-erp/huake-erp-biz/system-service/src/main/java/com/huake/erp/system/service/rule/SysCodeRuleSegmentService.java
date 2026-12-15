package com.huake.erp.system.service.rule;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.system.dao.SysCodeRuleSegmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 编码规则分段表
 *
 * @author xiaokang
 * @since 2025-06-09
 */
@Slf4j
@Service
public class SysCodeRuleSegmentService extends ServiceImpl<SysCodeRuleSegmentMapper, SysCodeRuleSegment> {


    public void deleteByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<SysCodeRuleSegment>().in(SysCodeRuleSegment::getBillId, billIds));
    }


    /**
     * 构建编码分段唯一标识
     *
     * @param codeRuleBill    编码规则
     * @param codeRuleSegment 编码规则分段
     * @return 唯一标识
     */
    public String buildUniqueSegmentKey(SysCodeRuleBill codeRuleBill, SysCodeRuleSegment codeRuleSegment) {
        String recordId = codeRuleBill.getCodeUniqueKey() +
                codeRuleSegment.getSegmentType() +
                codeRuleSegment.getSegmentOrder() +
                codeRuleSegment.getSegmentValue().toUpperCase();
        return DigestUtil.md5Hex(recordId);
    }

}




