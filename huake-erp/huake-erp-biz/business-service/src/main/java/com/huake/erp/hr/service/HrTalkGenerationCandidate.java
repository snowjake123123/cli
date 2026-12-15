package com.huake.erp.hr.service;

import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.vo.resp.HrTalkApplySourceVo;

import java.time.LocalDateTime;

/**
 * 同一租户内待按目标生成时刻执行的面谈候选。
 *
 * @param rule 适用的启用规则
 * @param apply 触发申请单
 * @param generationTime 目标生成时刻，按上海时区计算；配置无效时为空
 * @param canGenerate 是否为本次提交即时生成或定时入口所在分钟到期候选；否则仅消耗机会
 * @author 杨海生
 * @since 2026-10-30
 */
public record HrTalkGenerationCandidate(HrTalkRule rule, HrTalkApplySourceVo apply,
                                        LocalDateTime generationTime, boolean canGenerate) {
}
