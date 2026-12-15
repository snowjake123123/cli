package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomInternalUserBindMapper;
import com.huake.erp.wecom.dto.InternalUserPageDto;
import com.huake.erp.wecom.dto.WecomOrgBindOverviewCountDto;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDept;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.entity.WecomExternalCustomerFollow;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.entity.WecomInternalUserBind;
import com.huake.erp.wecom.entity.WecomInternalUserDept;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomOrgConfig;
import com.huake.erp.wecom.entity.WecomSyncTask;
import com.huake.erp.wecom.vo.resp.CallbackConfigRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppCreateBindRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRespVo;
import com.huake.erp.wecom.vo.resp.FollowRespVo;
import com.huake.erp.wecom.vo.resp.InternalUserRespVo;
import com.huake.erp.wecom.vo.resp.OrgBindOverviewRespVo;
import com.huake.erp.wecom.vo.resp.OrgBindRespVo;
import com.huake.erp.wecom.vo.resp.OrgConfigRespVo;
import com.huake.erp.wecom.vo.resp.SyncTaskRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 企业微信管理端响应装配器，统一处理批量关联查询和敏感字段展示。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Component
public class WecomResponseAssembler {

    @Resource
    private WecomInternalUserBindService internalUserBindService;
    @Resource
    private WecomInternalUserDeptService internalUserDeptService;
    @Resource
    private WecomDeptService deptService;
    @Resource
    private WecomExternalCustomerRelationService externalCustomerRelationService;
    @Resource
    private WecomExternalCustomerFollowService externalCustomerFollowService;
    @Resource
    private WecomInternalUserService internalUserService;
    @Resource
    private WecomInternalUserBindMapper internalUserBindMapper;

    /**
     * 装配企微自建应用响应，公网地址由领域服务按应用配置计算后传入。
     */
    public CorpAppRespVo toCorpAppVo(WecomCorpApp app, String publicBaseUrl) {
        CorpAppRespVo result = new CorpAppRespVo();
        result.setCorpAppId(app.getCorpAppId());
        result.setCorpId(app.getCorpId());
        result.setCorpName(app.getCorpName());
        result.setAgentId(app.getAgentId());
        result.setAgentName(app.getAgentName());
        result.setTrustedDomain(app.getTrustedDomain());
        result.setPublicBaseUrl(publicBaseUrl);
        result.setCallbackStatus(app.getCallbackStatus());
        result.setAppStatus(app.getAppStatus());
        result.setCapabilityJson(app.getCapabilityJson());
        result.setLastCheckTime(app.getLastCheckTime());
        result.setLastErrorCode(app.getLastErrorCode());
        result.setLastErrorMessage(app.getLastErrorMessage());
        result.setCreateTime(app.getCreateTime());
        return result;
    }

    /**
     * 装配只向有回调配置权限的管理员返回的回调材料。
     */
    public CallbackConfigRespVo toCallbackConfigVo(
            WecomCorpApp app, String callbackBaseUrl,
            String callbackToken, String encodingAesKey) {
        CallbackConfigRespVo result = new CallbackConfigRespVo();
        result.setCallbackUrl(callbackBaseUrl + "/open/wecom/callback/" + app.getCallbackKey());
        result.setCallbackToken(callbackToken);
        result.setEncodingAesKey(encodingAesKey);
        result.setCallbackStatus(app.getCallbackStatus());
        return result;
    }

    /**
     * 装配首次创建应用和组织绑定响应，不回显回调材料。
     */
    public CorpAppCreateBindRespVo toCorpAppCreateBindVo(
            WecomCorpApp app, WecomOrgBind bind,
            WecomConstants.CorpAppBindMode bindMode, String callbackBaseUrl, String callbackToken, String encodingAesKey) {
        CorpAppCreateBindRespVo result = new CorpAppCreateBindRespVo();
        result.setBindMode(bindMode.getValue());
        result.setCorpAppId(app.getCorpAppId());
        result.setOrgBindId(bind.getOrgBindId());
        result.setCorpId(app.getCorpId());
        result.setCorpName(app.getCorpName());
        result.setAgentId(app.getAgentId());
        result.setAgentName(app.getAgentName());
        result.setBindStatus(bind.getBindStatus());
        result.setCallbackStatus(app.getCallbackStatus());
        result.setCallbackUrl(callbackBaseUrl + "/open/wecom/callback/" + app.getCallbackKey());
        result.setCallbackToken(callbackToken);
        result.setEncodingAesKey(encodingAesKey);
        return result;
    }

    /**
     * 装配 ERP 组织与企微企业绑定响应。
     */
    public OrgBindRespVo toOrgBindVo(WecomOrgBind bind, WecomCorpApp app) {
        OrgBindRespVo result = new OrgBindRespVo();
        result.setOrgBindId(bind.getOrgBindId());
        result.setOrgId(bind.getOrgId());
        result.setCorpAppId(bind.getCorpAppId());
        result.setCorpId(bind.getCorpId());
        result.setCorpName(app.getCorpName());
        result.setBindStatus(bind.getBindStatus());
        result.setCallbackStatus(app.getCallbackStatus());
        result.setSyncStatus(bind.getSyncStatus());
        result.setBindTime(bind.getBindTime());
        result.setActivateTime(bind.getActivateTime());
        result.setLastFullSyncTime(bind.getLastFullSyncTime());
        return result;
    }

    /**
     * 装配组织绑定概览和员工、外部联系人统计。
     */
    public OrgBindOverviewRespVo toOrgBindOverviewVo(
            WecomOrgBind bind, WecomCorpApp app, WecomOrgBindOverviewCountDto count) {
        OrgBindOverviewRespVo result = new OrgBindOverviewRespVo();
        OrgBindRespVo base = toOrgBindVo(bind, app);
        result.setOrgBindId(base.getOrgBindId());
        result.setOrgId(base.getOrgId());
        result.setCorpAppId(base.getCorpAppId());
        result.setCorpId(base.getCorpId());
        result.setCorpName(base.getCorpName());
        result.setBindStatus(base.getBindStatus());
        result.setCallbackStatus(base.getCallbackStatus());
        result.setSyncStatus(base.getSyncStatus());
        result.setBindTime(base.getBindTime());
        result.setActivateTime(base.getActivateTime());
        result.setLastFullSyncTime(base.getLastFullSyncTime());
        result.setInternalUserTotal(defaultZero(count.getInternalUserTotal()));
        result.setInternalUserMatched(defaultZero(count.getInternalUserMatched()));
        result.setUnInternalUserMatched(result.getInternalUserTotal() - result.getInternalUserMatched());
        result.setExternalCustomerTotal(defaultZero(count.getExternalCustomerTotal()));
        result.setExternalCustomerMatched(defaultZero(count.getExternalCustomerMatched()));
        result.setUnExternalCustomerMatched(result.getExternalCustomerTotal() - result.getExternalCustomerMatched());
        return result;
    }

    private Long defaultZero(Long value) {
        return value == null ? 0L : value;
    }

    /**
     * 装配异步同步任务响应。
     */
    public SyncTaskRespVo toSyncTaskVo(WecomSyncTask task) {
        SyncTaskRespVo result = new SyncTaskRespVo();
        result.setSyncTaskId(task.getSyncTaskId());
        result.setOrgBindId(task.getOrgBindId());
        result.setTaskType(task.getTaskType());
        result.setTaskStatus(task.getTaskStatus());
        result.setTotalCount(task.getTotalCount());
        result.setSuccessCount(task.getSuccessCount());
        result.setFailCount(task.getFailCount());
        result.setRetryCount(task.getRetryCount());
        result.setErrorCode(task.getErrorCode());
        result.setErrorMessage(task.getErrorMessage());
        result.setStartTime(task.getStartTime());
        result.setFinishTime(task.getFinishTime());
        result.setCreateTime(task.getCreateTime());
        return result;
    }

    /**
     * 装配组织级企微自动化配置。
     */
    public OrgConfigRespVo toOrgConfigVo(WecomOrgConfig config) {
        OrgConfigRespVo result = new OrgConfigRespVo();
        result.setOrgConfigId(config.getOrgConfigId());
        result.setOrgBindId(config.getOrgBindId());
        result.setDisableErpUserOnWecomExit(
                config.getDisableErpUserOnWecomExit() == null
                        || WecomConstants.SwitchStatus.OPEN.matches(
                        config.getDisableErpUserOnWecomExit()));
        result.setSyncExternalFollowersToCustomerOwner(
                WecomConstants.SwitchStatus.OPEN.matches(
                        config.getSyncExternalFollowersToCustomerOwner()));
        return result;
    }

    /**
     * 批量装配当前页内部员工，避免逐员工查询绑定和部门信息。
     */
    public List<InternalUserRespVo> buildInternalUserResponses(
            WecomOrgBind orgBind, List<WecomInternalUser> users) {
        if (users == null || users.isEmpty()) {
            return List.of();
        }
        List<Long> internalUserIds = users.stream()
                .map(WecomInternalUser::getInternalUserId).toList();
        Map<Long, WecomInternalUserBind> bindByUserId = internalUserBindService.list(
                        new LambdaQueryWrapper<WecomInternalUserBind>()
                                .eq(WecomInternalUserBind::getOrgBindId, orgBind.getOrgBindId())
                                .in(WecomInternalUserBind::getInternalUserId, internalUserIds))
                .stream().collect(Collectors.toMap(
                        WecomInternalUserBind::getInternalUserId,
                        item -> item,
                        (first, ignored) -> first));
        List<WecomInternalUserDept> userDeptRelations = internalUserDeptService.list(
                new LambdaQueryWrapper<WecomInternalUserDept>()
                        .in(WecomInternalUserDept::getInternalUserId, internalUserIds));
        List<Long> deptIds = userDeptRelations.stream()
                .map(WecomInternalUserDept::getWecomDeptId)
                .distinct().toList();
        Map<Long, String> deptNameById = deptIds.isEmpty()
                ? Map.of()
                : deptService.listByIds(deptIds).stream().collect(Collectors.toMap(
                WecomDept::getDeptId, WecomDept::getDeptName,
                (first, ignored) -> first));
        Map<Long, List<String>> deptNamesByUserId = userDeptRelations.stream()
                .collect(Collectors.groupingBy(
                        WecomInternalUserDept::getInternalUserId,
                        Collectors.mapping(
                                item -> deptNameById.get(item.getWecomDeptId()),
                                Collectors.filtering(Objects::nonNull, Collectors.toList()))));
        return users.stream()
                .map(user -> toInternalUserVo(
                        user, bindByUserId.get(user.getInternalUserId()),
                        deptNamesByUserId.getOrDefault(user.getInternalUserId(), List.of())
                ))
                .toList();
    }

    /**
     * 将分页SQL一次返回的员工行转换为接口响应。
     *
     * <p>分页查询已包含绑定关系、ERP用户姓名和部门名称，不再触发额外关联查询。</p>
     */
    public InternalUserRespVo toInternalUserPageResponse(InternalUserPageDto row) {
        InternalUserRespVo result = new InternalUserRespVo();
        result.setInternalUserId(row.getInternalUserId());
        result.setInternalUserBindId(row.getInternalUserBindId());
        result.setWecomUserId(row.getWecomUserId());
        result.setUserName(row.getUserName());
        result.setMobile(row.getMobile());
        result.setEmail(row.getEmail());
        result.setSensitiveAuthStatus(row.getSensitiveAuthStatus());
        result.setMatchStatus(row.getMatchStatus());
        result.setMatchTime(row.getMatchTime());
        result.setPosition(row.getPosition());
        result.setAvatarUrl(row.getAvatarUrl());
        result.setIsActive(row.getIsActive());
        result.setBindStatus(row.getBindStatus());
        result.setSysUserId(row.getSysUserId());
        result.setAccountId(row.getAccountId());
        result.setSysUserRealName(row.getSysUserRealName());
        result.setSysUserPhoneNumber(row.getSysUserPhoneNumber());
        result.setDepartmentNames(splitDepartmentNames(row.getDepartmentNames()));
        result.setLastSyncTime(row.getLastSyncTime());
        result.setQuitTime(row.getQuitTime());
        return result;
    }

    /**
     * 批量装配当前页外部联系人、档案关系及跟进人信息。
     */
    public List<ExternalCustomerRespVo> buildExternalCustomerResponses(
            WecomOrgBind orgBind, List<WecomExternalCustomer> customers) {
        if (customers == null || customers.isEmpty()) {
            return List.of();
        }
        List<Long> externalCustomerIds = customers.stream()
                .map(WecomExternalCustomer::getExternalCustomerId).toList();
        Map<Long, List<ExternalCustomerRelationRespVo>> relationsByCustomer = externalCustomerRelationService.listRelationsByCustomers(orgBind, externalCustomerIds);
        List<WecomExternalCustomerFollow> followRelations =
                externalCustomerFollowService.list(
                        new LambdaQueryWrapper<WecomExternalCustomerFollow>()
                                .in(WecomExternalCustomerFollow::getExternalCustomerId,
                                        externalCustomerIds));
        Long currentInternalUserId = getCurrentMatchedInternalUserId(orgBind);
        List<Long> internalUserIds = followRelations.stream()
                .map(WecomExternalCustomerFollow::getInternalUserId)
                .distinct().toList();

        List<WecomInternalUser> internalUsers = internalUserService.listByIds(internalUserIds);
        Map<Long, WecomInternalUser> internalUserMap = internalUsers.stream().collect(Collectors.toMap(WecomInternalUser::getInternalUserId, Function.identity()));
        Map<Long, List<WecomExternalCustomerFollow>> followEntitiesByCustomer = followRelations.stream()
                .collect(Collectors.groupingBy(WecomExternalCustomerFollow::getExternalCustomerId));
        Map<Long, List<FollowRespVo>> followsByCustomer = followRelations.stream()
                .collect(Collectors.groupingBy(
                        WecomExternalCustomerFollow::getExternalCustomerId,
                        Collectors.mapping(
                                item -> toFollowVo(item, internalUserMap.get(item.getInternalUserId())),
                                Collectors.toList())));
        return customers.stream()
                .map(customer -> toExternalCustomerVo(
                        customer,
                        relationsByCustomer.getOrDefault(
                                customer.getExternalCustomerId(), List.of()),
                        followsByCustomer.getOrDefault(customer.getExternalCustomerId(), List.of()),
                        resolveRemarkName(
                                followEntitiesByCustomer.getOrDefault(customer.getExternalCustomerId(), List.of()),
                                currentInternalUserId)
                ))
                .toList();
    }

    /**
     * 复制 MyBatis-Plus 分页元数据并替换响应记录类型。
     */
    public <S, T> Page<T> copyPage(Page<S> source, List<T> records) {
        Page<T> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(records);
        return result;
    }

    private InternalUserRespVo toInternalUserVo(
            WecomInternalUser user, WecomInternalUserBind bind,
            List<String> departmentNames) {
        InternalUserRespVo result = new InternalUserRespVo();
        result.setInternalUserId(user.getInternalUserId());
        result.setWecomUserId(user.getWecomUserId());
        result.setUserName(user.getUserName());
        result.setMobile(user.getMobile());
        result.setEmail(user.getEmail());
        result.setSensitiveAuthStatus(user.getSensitiveAuthStatus());
        result.setPosition(user.getPosition());
        result.setAvatarUrl(user.getAvatarUrl());
        result.setIsActive(user.getIsActive());
        result.setLastSyncTime(user.getLastSyncTime());
        if (bind != null) {
            result.setInternalUserBindId(bind.getInternalUserBindId());
            result.setMatchStatus(bind.getMatchStatus());
            result.setMatchTime(bind.getMatchTime());
            result.setBindStatus(bind.getBindStatus());
            if (WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(bind.getMatchStatus())) {
                result.setSysUserId(bind.getSysUserId());
                result.setAccountId(bind.getAccountId());
            }
        }
        result.setDepartmentNames(departmentNames);
        return result;
    }

    /**
     * 将SQL中的GROUP_CONCAT部门名称恢复为接口所需的列表。
     */
    private List<String> splitDepartmentNames(String departmentNames) {
        if (departmentNames == null || departmentNames.isBlank()) {
            return List.of();
        }
        return Arrays.stream(departmentNames.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private ExternalCustomerRespVo toExternalCustomerVo(
            WecomExternalCustomer customer,
            List<ExternalCustomerRelationRespVo> relations,
            List<FollowRespVo> follows, String remarkName) {
        ExternalCustomerRespVo result = new ExternalCustomerRespVo();
        result.setExternalCustomerId(customer.getExternalCustomerId());
        result.setExternalUserId(customer.getExternalUserId());
        result.setCustomerName(customer.getCustomerName());
        result.setRemarkName(remarkName);
        result.setAvatarUrl(customer.getAvatarUrl());
        result.setGender(customer.getGender());
        result.setMobile1(customer.getMobile1());
        result.setMobile2(customer.getMobile2());
        result.setMobileSource(customer.getMobileSource());
        result.setCorpName(customer.getCorpName());
        result.setCorpFullName(customer.getCorpFullName());
        result.setPosition(customer.getPosition());
        result.setExternalStatus(customer.getExternalStatus());
        result.setLastSyncTime(customer.getLastSyncTime());
        result.setRelations(relations);
        result.setFollows(follows);
        return result;
    }

    /**
     * 根据当前查看人和企微跟进关系确定外部联系人的展示备注。
     */
    private String resolveRemarkName(List<WecomExternalCustomerFollow> followRelations,
                                     Long currentInternalUserId) {
        List<WecomExternalCustomerFollow> activeFollows = followRelations.stream()
                .filter(item -> WecomConstants.ExternalCustomerFollowStatus.NORMAL.getValue().equals(item.getFollowStatus()))
                .toList();
        if (activeFollows.isEmpty()) {
            return null;
        }
        if (currentInternalUserId != null) {
            for (WecomExternalCustomerFollow follow : activeFollows) {
                if (currentInternalUserId.equals(follow.getInternalUserId())) {
                    return blankToNull(follow.getRemark());
                }
            }
        }
        return activeFollows.stream()
                .min(Comparator.comparing(WecomExternalCustomerFollow::getFollowCreateTime,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(WecomExternalCustomerFollow::getExternalCustomerFollowId))
                .map(WecomExternalCustomerFollow::getRemark)
                .map(this::blankToNull)
                .orElse(null);
    }

    private Long getCurrentMatchedInternalUserId(WecomOrgBind orgBind) {
        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (currentUserId == null) {
            return null;
        }
        WecomInternalUserBind bind = internalUserBindMapper.selectMatchedByOrgAndSysUser(
                orgBind.getOrgBindId(), currentUserId, orgBind.getTenantId());
        return bind == null ? null : bind.getInternalUserId();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private FollowRespVo toFollowVo(
            WecomExternalCustomerFollow source, WecomInternalUser internalUser) {
        FollowRespVo result = new FollowRespVo();
        result.setInternalUserId(source.getInternalUserId());
        if (internalUser != null) {
            result.setInternalUserName(internalUser.getUserName());
            result.setIsActive(internalUser.getIsActive());
        }
        result.setRemark(source.getRemark());
        result.setDescription(source.getDescription());
        result.setFollowStatus(source.getFollowStatus());
        result.setTagsJson(source.getTagsJson());
        result.setFollowCreateTime(source.getFollowCreateTime());
        return result;
    }

}
