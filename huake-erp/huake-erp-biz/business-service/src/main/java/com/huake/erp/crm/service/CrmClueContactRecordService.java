package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactRecords;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmClueContactRecordMapper;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupLedgerService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 线索联系记录统一删除，在同一事务内撤销客户跟进依据。
 *
 * @author 杨海生
 * @since 2026-11-17
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CrmClueContactRecordService extends ServiceImpl<CrmClueContactRecordMapper, BoClueContactRecords> {

    private final CrmFollowupLedgerService ledgerService;
    private final CrmFollowedUpCommonService commonService;
    private final SysUserAuthScopeService userAuthScopeService;

    /**
     * 在混合删除其他来源前校验线索记录，避免无效来源被静默忽略。
     *
     * @param ids 待删记录主键
     * @param customerId 客户入口限定的客户；线索入口为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void checkData(List<Long> ids, Long customerId) {
        loadForDeletion(ids, customerId);
    }

    /**
     * 删除真实来源后，按保存时的客户和分管代次回算。
     *
     * @param ids 待删记录主键
     * @param customerId 客户入口限定的客户；线索入口为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids, Long customerId) {
        log.debug("线索联系记录删除开始，customerId={}, count={}", customerId, ids == null ? 0 : ids.size());
        // 1. 锁定原记录并沿用线索所属人及上级的操作范围。
        List<BoClueContactRecords> records = loadForDeletion(ids, customerId);
        if (records.isEmpty()) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> sourceIds = records.stream().map(BoClueContactRecords::getId).toList();
        List<CrmFollowupAction> facts = ledgerService.prepareClueContactDeletion(
                sourceIds, simpleUser.getOrgId(), simpleUser.getTenantId());
        // 2. 删除和依据失效共用事务；失败时不产生成功回算。
        if (!removeByIds(sourceIds)) {
            throw new ServiceException(EdmErrorCode.CLUE_CONTACT_RECORD_NOT_EXIST);
        }
        commonService.clueContactsDeleted(sourceIds, facts, simpleUser.getOrgId(), simpleUser.getTenantId());
        log.info("线索联系记录删除并回算完成，orgId={}, count={}", simpleUser.getOrgId(), sourceIds.size());
    }

    /**
     * 按固定顺序锁定来源及当前线索，权限不能只依靠前端按钮。
     */
    private List<BoClueContactRecords> loadForDeletion(List<Long> ids, Long customerId) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().sorted().toList();
        if (distinctIds.isEmpty()) {
            throw new ServiceException(EdmErrorCode.CLUE_CONTACT_RECORD_NOT_EXIST);
        }
        List<BoClueContactRecords> records = list(new LambdaQueryWrapper<BoClueContactRecords>()
                .eq(BoClueContactRecords::getOrgId, simpleUser.getOrgId())
                .in(BoClueContactRecords::getId, distinctIds)
                .orderByAsc(BoClueContactRecords::getId).last("for update"));
        if (records.isEmpty()) {
            return records;
        }
        if (records.size() != distinctIds.size()) {
            throw new ServiceException(EdmErrorCode.CLUE_CONTACT_RECORD_NOT_EXIST);
        }
        List<Long> clueIds = records.stream().map(BoClueContactRecords::getClueId).distinct().toList();
        List<BoClueBase> clues = baseMapper.selectClues(clueIds, simpleUser.getOrgId());
        if (clues.size() != clueIds.size()
                || (customerId != null && clues.stream().anyMatch(clue -> !Objects.equals(customerId, clue.getCustomerId())))) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        Set<Long> scope = new HashSet<>(userAuthScopeService.getScopeAsLeaderWithSub(simpleUser.getOrgId(), simpleUser.getUserId()));
        scope.add(simpleUser.getUserId());
        if (!SecurityUtil.getUser().isOrgGeneralManager()
                && clues.stream().anyMatch(clue -> !scope.contains(clue.getOwnerBy()))) {
            throw new ServiceException(EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        }
        return records;
    }
}
