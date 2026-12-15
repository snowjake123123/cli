package com.huake.erp.wecom.service;

import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.user.service.SysUserExpansionService;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomExternalCustomerRelationMapper;
import com.huake.erp.wecom.dao.WecomInternalUserBindMapper;
import com.huake.erp.wecom.dao.WecomOrgConfigMapper;
import com.huake.erp.wecom.dto.DepartedUserReconcileItem;
import com.huake.erp.wecom.dto.OwnerReconcileItem;
import com.huake.erp.wecom.dto.WecomSyncExecutionResult;
import com.huake.erp.wecom.entity.WecomOrgBind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 企业微信配置驱动的 ERP 数据对账执行器。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomSyncReconcileExecutor {

    @Resource
    private WecomOrgConfigMapper orgConfigMapper;
    @Resource
    private WecomExternalCustomerRelationMapper externalCustomerRelationMapper;
    @Resource
    private WecomInternalUserBindMapper internalUserBindMapper;
    @Resource
    private WecomArchiveFacade archiveFacade;
    @Resource
    private SysUserExpansionService sysUserExpansionService;

    /**
     * 将 CUSTOMER 主关联下的企微跟进人追加为 ERP 客户分管人。
     */
    public WecomSyncExecutionResult reconcileCustomerOwners(WecomOrgBind orgBind) {
        var config = orgConfigMapper.selectByOrgBind(orgBind.getOrgBindId(), orgBind.getTenantId());
        if (config == null || !WecomConstants.SwitchStatus.OPEN.matches(
                config.getSyncExternalFollowersToCustomerOwner())) {
            log.info("客户分管人对账开关已关闭，跳过任务，orgBindId = {}", orgBind.getOrgBindId());
            return WecomSyncExecutionResult.success(0);
        }
        List<OwnerReconcileItem> items = externalCustomerRelationMapper.selectOwnerReconcileItems(orgBind.getOrgBindId(), orgBind.getTenantId());
        WecomSyncExecutionResult result = new WecomSyncExecutionResult(items.size());
        Set<String> processedArchiveOwners = new LinkedHashSet<>();
        for (OwnerReconcileItem item : items) {
            String archiveOwnerKey = item.getArchiveId() + ":" + item.getSysUserId();
            if (!processedArchiveOwners.add(archiveOwnerKey)) {
                continue;
            }
            try {
                archiveFacade.syncOwner(
                        orgBind.getTenantId(), orgBind.getOrgId(), WecomConstants.ArchiveType.CUSTOMER.getValue(),
                        item.getArchiveId(), item.getSysUserId(),
                        CommonConstants.SYSTEM_BY);
                result.increaseSuccess();
            } catch (Exception exception) {
                result.recordFailure("WECOM_OWNER_SYNC_CONFLICT", truncate(exception.getMessage(), 1000));
                log.error("企微客户分管人对账单项失败，orgBindId = {}, externalCustomerId = {}, archiveId = {}, internalUserId = {}, sysUserId = {}",
                        orgBind.getOrgBindId(), item.getExternalCustomerId(),
                        item.getArchiveId(), item.getInternalUserId(),
                        item.getSysUserId(), exception);
            }
        }
        return result;
    }

    /**
     * 禁用已离职企微成员手工匹配的当前组织 ERP 用户。
     */
    public WecomSyncExecutionResult reconcileDepartedUsers(WecomOrgBind orgBind) {
        var config = orgConfigMapper.selectByOrgBind(
                orgBind.getOrgBindId(), orgBind.getTenantId());
        // 离职自动禁用默认开启；只有明确配置为0时才跳过。
        if (config != null && WecomConstants.SwitchStatus.CLOSE.matches(
                config.getDisableErpUserOnWecomExit())) {
            log.info("企微离职自动禁用ERP用户开关已关闭，跳过任务，orgBindId = {}",
                    orgBind.getOrgBindId());
            return WecomSyncExecutionResult.success(0);
        }
        List<DepartedUserReconcileItem> items =
                internalUserBindMapper.selectMatchedDepartedUsers(
                        orgBind.getOrgBindId(), orgBind.getCorpAppId(),
                        orgBind.getTenantId());
        WecomSyncExecutionResult result = new WecomSyncExecutionResult(items.size());
        Set<Long> processedSysUserIds = new LinkedHashSet<>();
        for (DepartedUserReconcileItem item : items) {
            if (!processedSysUserIds.add(item.getSysUserId())) {
                continue;
            }
            try {
                sysUserExpansionService.disableDepartedUserFromWecom(
                        item.getSysUserId(), orgBind.getTenantId(),
                        orgBind.getOrgId(), item.getQuitTime());
                result.increaseSuccess();
            } catch (Exception exception) {
                result.recordFailure("WECOM_DEPARTED_USER_DISABLE_FAILED",
                        truncate(exception.getMessage(), 1000));
                log.error("企微离职ERP用户禁用单项失败，orgBindId = {}, internalUserId = {}, sysUserId = {}",
                        orgBind.getOrgBindId(), item.getInternalUserId(),
                        item.getSysUserId(), exception);
            }
        }
        return result;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "未知错误";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
