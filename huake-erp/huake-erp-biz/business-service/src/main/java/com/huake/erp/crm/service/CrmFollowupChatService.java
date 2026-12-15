package com.huake.erp.crm.service;

import com.huake.erp.crm.dao.CrmFollowupChatMapper;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupLedgerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 日聚合真正关联客户后登记有效跟进，不将聊天发生时间倒推为成功时间。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrmFollowupChatService {

    private final CrmFollowupChatMapper mapper;
    private final CrmFollowupLedgerService ledgerService;
    private final CrmFollowedUpCommonService commonService;

    /**
     * 保存首次成功事实；重复关联、重复同步均沿用同一个日聚合身份。
     *
     * @param customerId 指定客户；为空时按同步范围查询
     * @param createdAfter 本次生成或关联的起始时间
     * @param orgId 当前组织
     * @param tenantId 当前租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void associated(Long customerId, Date createdAfter, Long orgId, Long tenantId) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(tenantId, orgId, -1L));
        try {
            mapper.rememberAssociations(customerId, createdAfter, orgId, tenantId);
            List<CrmFollowupAction> facts = mapper.selectAssociated(customerId, createdAfter, orgId, tenantId);
            if (facts.isEmpty()) {
                return;
            }
            List<CrmFollowupAction> accepted = ledgerService.record(facts);
            commonService.recalculateContactDeadlines(accepted);
            log.debug("聚合沟通有效跟进已登记，orgId={}，customerId={}，新增事实数={}", orgId, customerId, accepted.size());
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
