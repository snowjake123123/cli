package com.huake.erp.system.service.rule;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.buildin.MCodeRuleBill;
import com.huake.erp.model.system.entity.buildin.MCodeRuleSegment;
import com.huake.erp.system.dao.MCodeRuleSegmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 编码规则分段表
 *
 * @author xiaokang
 * @since 2025-06-09
 */
@Slf4j
@Service
public class MCodeRuleSegmentService extends ServiceImpl<MCodeRuleSegmentMapper, MCodeRuleSegment> {


    /**
     * 构建编码分段唯一标识
     *
     * @param codeRuleBill    编码规则
     * @param codeRuleSegment 编码规则分段
     * @return 唯一标识
     */
    public String buildUniqueSegmentKey(MCodeRuleBill codeRuleBill, MCodeRuleSegment codeRuleSegment) {
        String recordId = codeRuleBill.getCodeUniqueKey() +
                codeRuleSegment.getSegmentType() +
                codeRuleSegment.getSegmentOrder() +
                codeRuleSegment.getSegmentValue().toUpperCase();
        return DigestUtil.md5Hex(recordId);
    }

}




