package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignAccountMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignDomainMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTemplateMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignVariableConfigMapper;
import com.huake.erp.edm.service.umail.event.EdmUmailCampaignDispatchTriggerEvent;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignAccount;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignDomain;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import com.huake.erp.model.edm.enums.umail.EdmUmailAccountScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignOperateEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignOperationTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskBillingStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCustomerGroupTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCustomerSourceEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendTimeTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailTemplateVariableEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailYesNoEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignBasicInfoReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignContentEditReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignSaveReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignSendSettingReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignTemplateReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignVariableReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignFinishedDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignListResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignPageResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignRecipientPageResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailFunnelUserResp;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UMail营销活动管理服务
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Service
public class EdmUmailCampaignService extends ServiceImpl<EdmUmailCampaignMapper, EdmUmailCampaign> {
    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;
    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;
    @Resource
    private EdmUmailCampaignGroupMemberMapper groupSnapshotMapper;
    @Resource
    private EdmUmailCampaignTemplateMapper campaignTemplateMapper;
    @Resource
    private EdmUmailCampaignVariableConfigMapper variableConfigMapper;
    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;
    @Resource
    private EdmUmailCampaignAccountMapper campaignAccountMapper;
    @Resource
    private EdmUmailCampaignDomainMapper campaignDomainMapper;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private EdmUmailCampaignRecipientSupportService recipientSupportService;
    @Resource
    private EdmUmailCampaignSendSettingSupportService sendSettingSupportService;
    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;
    @Resource
    private EdmUmailCampaignSmartOptimizeSupportService smartOptimizeSupportService;
    @Resource
    private EdmUmailCampaignBillingSupportService billingSupportService;
    @Resource
    private EdmUmailCampaignDetailSupportService campaignDetailSupportService;
    @Resource
    private EdmUmailCustomerGroupService edmUmailCustomerGroupService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private EdmUmailCampaignOperateLockSupportService campaignOperateLockSupportService;
    @Resource
    private EdmUMailDataClearService edmUMailDataClearService;

    /**
     * 分页查询活动列表
     */
    public EdmUmailCampaignListResp getPage(EdmUmailCampaignPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        if (Objects.nonNull(req.getEndTime())) {
            req.setEndTime(DateUtil.endOfDay(req.getEndTime()));
        }
        Page<EdmUmailCampaignPageResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        page = baseMapper.getPage(page, req);

        // 批量回填创建人名称
        if (CollUtil.isNotEmpty(page.getRecords())) {
            List<Long> userIds = page.getRecords().stream()
                    .map(EdmUmailCampaignPageResp::getCreateBy)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, String> userIdNameMap = sysUserQueryService.getUserIdNameMapByUserIds(userIds);
            page.getRecords().forEach(r -> r.setCreateByName(userIdNameMap.get(r.getCreateBy())));
        }

        // 组装列表响应（分页 + 统计更新时间）
        EdmUmailCampaignListResp listResp = new EdmUmailCampaignListResp();
        listResp.setPage(page);
        // 从Redis读取统计更新时间
        String redisKey = String.format(CommonCachePrefix.UMAIL_CAMPAIGN_STAT_REFRESH,
                user.getTenantId(), user.getOrgId());
        Object refreshTime = RedisUtil.strGet(redisKey);
        if (refreshTime != null) {
            listResp.setStatRefreshTime(refreshTime.toString());
        }
        return listResp;
    }

    /**
     * 创建人动态漏斗
     */
    public Page<EdmUmailFunnelUserResp> funnelCreateBy(EdmUmailCampaignPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());

        Page<EdmUmailFunnelUserResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        return baseMapper.funnelCreateBy(page, req);
    }

    /**
     * 活动详情
     * 保留普通/编辑详情能力，已结束活动仅返回基础信息和模板数据
     */
    public BaseResult<EdmUmailCampaignDetailResp> getDetail(Long id) {
        EdmUmailCampaign campaign = baseMapper.selectById(id);
        // 活动属于其它组织时按无数据处理，避免用其它组织的id查看活动
        if (Objects.isNull(campaign) || !Objects.equals(campaign.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignViewPermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }

        return BaseResult.ofSuccess(buildCampaignDetailResp(campaign));
    }

    /**
     * 已结束活动详情，专供查看页面使用
     */
    public BaseResult<EdmUmailCampaignFinishedDetailResp> getFinishedDetail(Long id) {
        EdmUmailCampaign campaign = baseMapper.selectById(id);
        // 活动属于其它组织时按无数据处理，避免用其它组织的id查看活动
        if (Objects.isNull(campaign) || !Objects.equals(campaign.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignViewPermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        if (!Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.FINISHED.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_ERROR);
        }

        List<EdmUmailCampaignTemplate> templates = campaignDetailSupportService.listCampaignTemplates(campaign.getId());
        EdmUmailCampaignFinishedDetailResp resp = new EdmUmailCampaignFinishedDetailResp();
        BeanUtils.copyProperties(campaign, resp);
        resp.setCreateByName(resolveCreateByName(campaign));
        campaignDetailSupportService.fillFinishedDetail(campaign, templates, resp);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 新增活动
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailCampaignDetailResp> insertCampaign(EdmUmailCampaignSaveReq req) {
        return saveCampaign(req);
    }

    /**
     * 修改活动
     * 暂停态跳过整单校验，仅允许修改模板正文；草稿态走完整校验与全量更新
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailCampaignDetailResp> updateCampaign(EdmUmailCampaignSaveReq req) {
        return saveCampaign(req);
    }

    /**
     * 删除活动
     * 草稿 → 物理删除（含关联数据）
     * 非草稿 → 逻辑删除（除统计表外所有关联数据）+ 同步删除umail数据
     * 发送中 → 不可删除
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        List<EdmUmailCampaign> campaigns = baseMapper.selectByIds(idList);
        List<Long> physicalDeleteIds = new ArrayList<>();
        List<Long> logicalDeleteIds = new ArrayList<>();

        // 权限校验：仅创建人及其上级可删除
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        for (EdmUmailCampaign campaign : campaigns) {
            // 使用活动的orgId校验权限，与其他接口（详情、启动等）保持一致
            Set<Long> subUserIds = buildCampaignPermittedCreatorIds(user, campaign.getOrgId());
            if (!subUserIds.contains(campaign.getCreateBy())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DELETE_NO_PERMISSION);
            }
            if (Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SENDING_CANNOT_DELETE);
            }
            if (Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.DRAFT.getKey())) {
                physicalDeleteIds.add(campaign.getId());
            } else {
                logicalDeleteIds.add(campaign.getId());
            }
        }

        int count = 0;

        // 草稿：物理删除活动及所有关联数据
        if (CollUtil.isNotEmpty(physicalDeleteIds)) {
            deleteRelatedData(physicalDeleteIds);
            baseMapper.physicalDeleteByIds(physicalDeleteIds);
            count += physicalDeleteIds.size();
        }

        // 非草稿：逻辑删除（除统计表外所有关联数据）+ 同步删除umail数据
        if (CollUtil.isNotEmpty(logicalDeleteIds)) {
            // 先按活动逐个同步删除UMail远端资源及本地任务记录
            for (Long campaignId : logicalDeleteIds) {
                syncDeleteUmailData(campaignId);
            }

            // 逻辑删除关联数据（除edm_umail_campaign_stat外）
            logicalDeleteRelatedData(logicalDeleteIds);

            // 逻辑删除活动主表
            baseMapper.delete(new LambdaQueryWrapper<EdmUmailCampaign>()
                    .in(EdmUmailCampaign::getId, logicalDeleteIds));
            count += logicalDeleteIds.size();
        }

        return BaseResult.ofSuccess(count);
    }

    /**
     * 物理删除活动关联数据（草稿删除场景）
     */
    private void deleteRelatedData(List<Long> campaignIds) {
        campaignDomainMapper.physicalDeleteByCampaignIds(campaignIds);
        campaignAccountMapper.physicalDeleteByCampaignIds(campaignIds);
        campaignTaskMapper.physicalDeleteByCampaignIds(campaignIds);
        // 先查模板以便删除关联变量和附件
        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .in(EdmUmailCampaignTemplate::getCampaignId, campaignIds));
        if (CollUtil.isNotEmpty(templates)) {
            List<Long> tplIds = templates.stream()
                    .map(EdmUmailCampaignTemplate::getId)
                    .collect(Collectors.toList());
            variableConfigMapper.physicalDeleteByTemplateIds(tplIds);
            // 删除活动模板的附件关联关系
            sysFileService.deleteFileByObjIds(tplIds);
        }
        campaignTemplateMapper.physicalDeleteByCampaignIds(campaignIds);
        groupSnapshotMapper.physicalDeleteByCampaignIds(campaignIds);
        campaignStatMapper.physicalDeleteByCampaignIds(campaignIds);
    }

    /**
     * 逻辑删除活动关联数据（非草稿删除场景）
     * 除edm_umail_campaign_stat统计表外，其它关联表均逻辑删除
     */
    private void logicalDeleteRelatedData(List<Long> campaignIds) {
        // 域名关联
        campaignDomainMapper.delete(new LambdaQueryWrapper<EdmUmailCampaignDomain>()
                .in(EdmUmailCampaignDomain::getCampaignId, campaignIds));
        // 账号关联
        campaignAccountMapper.delete(new LambdaQueryWrapper<EdmUmailCampaignAccount>()
                .in(EdmUmailCampaignAccount::getCampaignId, campaignIds));
        // 任务已在同步删除UMail数据时一并逻辑删除
        // 先查模板ID以便逻辑删除关联变量和附件
        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .in(EdmUmailCampaignTemplate::getCampaignId, campaignIds));
        if (CollUtil.isNotEmpty(templates)) {
            List<Long> tplIds = templates.stream()
                    .map(EdmUmailCampaignTemplate::getId)
                    .collect(Collectors.toList());
            // 变量配置
            variableConfigMapper.delete(new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                    .in(EdmUmailCampaignVariableConfig::getTemplateId, tplIds));
            // 删除活动模板的附件关联关系
            sysFileService.deleteFileByObjIds(tplIds);
        }
        // 模板
        campaignTemplateMapper.delete(new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                .in(EdmUmailCampaignTemplate::getCampaignId, campaignIds));
        // 客群快照
        groupSnapshotMapper.delete(new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                .in(EdmUmailCampaignGroupMember::getCampaignId, campaignIds));
        // 注意：edm_umail_campaign_stat 统计表不做逻辑删除
    }

    /**
     * 按活动ID同步删除UMail平台数据
     *
     * @param campaignId 活动ID
     */
    private void syncDeleteUmailData(Long campaignId) {
        edmUMailDataClearService.clearByCampaignIdStrict(campaignId);
    }

    /**
     * 统一活动操作入口
     */
    public BaseResult<Void> operate(Long id, Integer operation) {
        EdmUmailCampaignOperateEnum operateEnum = EdmUmailCampaignOperateEnum.getByKey(operation);
        if (operateEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_OPERATION_ERROR);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.START)) {
            return start(id);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.PAUSE)) {
            return pauseCampaign(id);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.RESUME)) {
            return resumeCampaign(id);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.STOP)) {
            return stopCampaign(id);
        }
        return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_OPERATION_ERROR);
    }

    /**
     * 启动活动 — 核心发送流程
     * 1. 校验必填项
     * 2. 按 template × target 拆分本地任务计划
     * 3. 活动置为发送中，真正的UMail上传/建任务交给后台分发
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> start(Long id) {
        EdmUmailCampaign campaign = baseMapper.selectById(id);
        if (Objects.isNull(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignOperatePermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        if (!Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.DRAFT.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        BaseResult<Void> sendConfigResult = dispatchSupportService.validateSendConfig(campaign);
        if (!sendConfigResult.isSuccess()) {
            return BaseResult.ofFail(sendConfigResult.errorCode());
        }
        BaseResult<Void> readyValidateResult = validateCampaignReadyForSend(campaign);
        if (!readyValidateResult.isSuccess()) {
            return BaseResult.ofFail(readyValidateResult.errorCode());
        }

        // 校验并获取模板
        BaseResult<List<EdmUmailCampaignTemplate>> templatesResult = dispatchSupportService.validateAndGetTemplates(campaign);
        if (!templatesResult.isSuccess()) {
            return BaseResult.ofFail(templatesResult.errorCode());
        }
        List<EdmUmailCampaignTemplate> templates = templatesResult.getData();

        BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = dispatchSupportService.buildSendTaskParam(campaign);
        if (!sendTaskParamResult.isSuccess()) {
            return BaseResult.ofFail(sendTaskParamResult.errorCode());
        }

        // 查询快照收件人
        List<EdmUmailCampaignGroupMember> allSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, id)
                        .orderByAsc(EdmUmailCampaignGroupMember::getId));
        BaseResult<Void> snapshotTargetResult = recipientSupportService.validateSnapshotTargetSelection(allSnapshots);
        if (!snapshotTargetResult.isSuccess()) {
            return BaseResult.ofFail(snapshotTargetResult.errorCode());
        }
        boolean groupMode = recipientSupportService.hasGroupSnapshots(allSnapshots);

        // todo 可以直接从活动主表取收件人数
        long totalRecipients = campaign.getPlanCount();
        List<EdmUmailCampaignGroupMember> recipientMembers = Collections.emptyList();
        LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap = new LinkedHashMap<>();
        if (groupMode) {
            orderedGroupMemberMap = recipientSupportService.buildOrderedGroupMemberMap(allSnapshots);
//            totalRecipients = orderedGroupMemberMap.values().stream().mapToLong(List::size).sum();
        } else {
            recipientMembers = recipientSupportService.distinctMembersByMail(allSnapshots);
//            totalRecipients = recipientMembers.size();
        }
        if (totalRecipients <= 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_EMPTY);
        }

        BaseResult<Void> smartOptimizeResult =
                smartOptimizeSupportService.validateSmartOptimizeRuntime(campaign, templates.size(), totalRecipients);
        if (!smartOptimizeResult.isSuccess()) {
            return BaseResult.ofFail(smartOptimizeResult.errorCode());
        }

        Date taskSendTime = dispatchSupportService.resolveTaskSendTime(campaign);
        boolean abEnabled = EdmUmailYesNoEnum.isYes(campaign.getAbEnabled());
        List<EdmUmailCampaignTask> localTasks;
        if (EdmUmailYesNoEnum.isYes(campaign.getSmartOptimizeEnabled())) {
            List<EdmUmailCampaignGroupMember> orderedRecipients = groupMode
                    ? recipientSupportService.flattenOrderedGroupMemberMap(orderedGroupMemberMap)
                    : recipientMembers;
            localTasks = smartOptimizeSupportService.buildSmartOptimizeInitialLocalTasks(
                    campaign, templates, orderedRecipients, groupMode, 1);
        } else if (groupMode) {
            localTasks = dispatchSupportService.buildLocalTaskPlansForGroupMode(
                    campaign, templates, orderedGroupMemberMap, buildGroupStartOffsetMap(orderedGroupMemberMap),
                    abEnabled, 1);
        } else {
            localTasks = dispatchSupportService.buildLocalTaskPlansForRecipientMode(
                    campaign, templates, recipientMembers, abEnabled, 1, 0);
        }
        if (CollUtil.isEmpty(localTasks)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_EMPTY);
        }

        BaseResult<Void> freezeResult = freezeLocalTasksWithEstimatedQuota(campaign, templates, localTasks);
        if (!freezeResult.isSuccess()) {
            return freezeResult;
        }
        try {
            campaignTaskMapper.physicalDeleteByCampaignIds(Collections.singletonList(id));
            dispatchSupportService.saveLocalTasks(localTasks);
            dispatchSupportService.finishCampaignStart(campaign, taskSendTime);
            triggerLocalDispatchQuietly(id, EdmUmailCampaignDispatchTriggerEvent.SOURCE_START);
            return BaseResult.ofSuccess();
        } catch (Exception e) {
            dispatchSupportService.releaseFrozenLocalTaskQuota(campaign, localTasks);
            throw e;
        }
    }

    /**
     * 智能优选推进：上一批发送完成后，自动淘汰最差模板并继续创建下一批任务
     */
    @Transactional(rollbackFor = Exception.class)
    public EdmUmailCampaignSmartOptimizeAdvanceResultEnum advanceSmartOptimize(Long campaignId) {
        return smartOptimizeSupportService.advanceSmartOptimize(campaignId);
    }

    /**
     * 发送中活动暂停
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> pauseCampaign(Long id) {
        return doCampaignOperateWithLock(id, EdmUmailCampaignOperateEnum.PAUSE);
    }

    /**
     * 本地分发异常次数达到上限后，系统自动暂停活动
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> pauseCampaignBySystem(Long id) {
        return doCampaignOperateWithLock(id, EdmUmailCampaignOperateEnum.PAUSE, true);
    }

    /**
     * 已暂停活动恢复，未发送的定时/延迟活动若已过发送时间则立即发送
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> resumeCampaign(Long id) {
        return doCampaignOperateWithLock(id, EdmUmailCampaignOperateEnum.RESUME);
    }

    /**
     * 发送中或已暂停活动结束
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> stopCampaign(Long id) {
        return doCampaignOperateWithLock(id, EdmUmailCampaignOperateEnum.STOP);
    }

    /**
     * 活动操作统一加锁，避免与本地分发建任务并发穿透
     */
    private BaseResult<Void> doCampaignOperateWithLock(Long id, EdmUmailCampaignOperateEnum operateEnum) {
        return doCampaignOperateWithLock(id, operateEnum, false);
    }

    /**
     * 活动操作统一加锁，系统自动暂停时跳过权限校验
     */
    private BaseResult<Void> doCampaignOperateWithLock(Long id, EdmUmailCampaignOperateEnum operateEnum,
                                                       boolean skipAccessPermission) {
        RLock lock = campaignOperateLockSupportService.tryLockForOperate(id);
        if (lock == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_OPERATE_CONFLICT);
        }
        try {
            EdmUmailCampaign campaign = baseMapper.selectById(id);
            if (Objects.isNull(campaign)) {
                return skipAccessPermission ? BaseResult.ofSuccess() : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
            }
            if (!skipAccessPermission) {
                BaseResult<Void> accessResult = validateCampaignOperatePermission(campaign);
                if (!accessResult.isSuccess()) {
                    return BaseResult.ofFail(accessResult.errorCode());
                }
            }
            BaseResult<Void> validateResult = validateCampaignOperateStatus(campaign, operateEnum);
            if (!validateResult.isSuccess()) {
                if (skipAccessPermission
                        && Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.PAUSE)
                        && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
                    return BaseResult.ofSuccess();
                }
                return validateResult;
            }
            List<EdmUmailCampaignTask> allTasks = listCampaignTasks(id);
            BaseResult<Void> refreshResult = refreshRemoteTaskSnapshot(allTasks);
            if (!refreshResult.isSuccess()) {
                return refreshResult;
            }
            if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.PAUSE)) {
                return doPauseCampaign(campaign, allTasks);
            }
            if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.RESUME)) {
                return doResumeCampaign(campaign, allTasks);
            }
            if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.STOP)) {
                return doStopCampaign(campaign, allTasks);
            }
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_OPERATION_ERROR);
        } finally {
            campaignOperateLockSupportService.unlockQuietly(lock);
        }
    }

    /**
     * 校验当前活动状态是否允许指定操作
     */
    private BaseResult<Void> validateCampaignOperateStatus(EdmUmailCampaign campaign, EdmUmailCampaignOperateEnum operateEnum) {
        if (campaign == null || operateEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.PAUSE)
                && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.RESUME)
                && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        if (Objects.equals(operateEnum, EdmUmailCampaignOperateEnum.STOP)
                && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())
                && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 暂停活动，先同步UMail远端状态，再更新本地状态
     */
    private BaseResult<Void> doPauseCampaign(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> allTasks) {
        if (!isUnsentTimedCampaign(campaign, allTasks)) {
            List<EdmUmailCampaignTask> remoteTasks = allTasks.stream()
                    .filter(this::shouldPauseRemoteTask)
                    .collect(Collectors.toList());
            BaseResult<Void> syncResult = syncTaskStatusWithUmail(remoteTasks, EdmUmailSendStatusEnum.PAUSED.getCode());
            if (!syncResult.isSuccess()) {
                return syncResult;
            }
            updateLocalTaskStatus(remoteTasks, EdmUmailSendStatusEnum.PAUSED.getCode());
        }
        updateTaskLocalStatus(selectActiveLocalTasks(allTasks), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey());
        campaign.setPauseTemplateChanged(0);
        updateLocalCampaignStatus(campaign, EdmUmailCampaignStatusEnum.PAUSED.getKey());
        return BaseResult.ofSuccess();
    }

    /**
     * 恢复活动，按是否改模版决定继续旧任务还是终止旧任务重建；
     * 未发送的定时/延迟活动若已过发送时间，则恢复后立即进入发送链路
     */
    private BaseResult<Void> doResumeCampaign(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> allTasks) {
        Date now = new Date();
        boolean unsentTimedCampaign = isUnsentTimedCampaign(campaign, allTasks);
        Date dispatchTime = null;
        if (unsentTimedCampaign) {
            dispatchTime = dispatchSupportService.resolveTaskSendTime(campaign);
        }
        BaseResult<Void> readyValidateResult = validateCampaignReadyForSend(campaign);
        if (!readyValidateResult.isSuccess()) {
            return BaseResult.ofFail(readyValidateResult.errorCode());
        }
        if (Objects.equals(campaign.getPauseTemplateChanged(), 1)) {
            return resumeCampaignWithTemplateChanged(campaign, allTasks);
        }
        BaseResult<Void> resumeFreezeResult = freezePendingLocalTasksOnResume(campaign, allTasks);
        if (!resumeFreezeResult.isSuccess()) {
            return resumeFreezeResult;
        }
        if (unsentTimedCampaign) {
            updateTaskLocalStatus(selectPausedLocalTasks(allTasks), EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey());
            campaign.setPauseTemplateChanged(0);
            updateLocalCampaignStatus(campaign, EdmUmailCampaignStatusEnum.SENDING.getKey());
            if (dispatchTime == null || !dispatchTime.after(now)) {
                triggerLocalDispatchQuietly(campaign.getId(), EdmUmailCampaignDispatchTriggerEvent.SOURCE_RESUME);
            }
            return BaseResult.ofSuccess();
        }
        List<EdmUmailCampaignTask> pausedRemoteTasks =
                selectRemoteTasksBySendStatus(allTasks, EdmUmailSendStatusEnum.PAUSED.getCode());
        BaseResult<Void> syncResult = syncTaskStatusWithUmail(pausedRemoteTasks, EdmUmailSendStatusEnum.SENDING.getCode());
        if (!syncResult.isSuccess()) {
            return syncResult;
        }
        updateLocalTaskStatus(pausedRemoteTasks, EdmUmailSendStatusEnum.SENDING.getCode());
        updateTaskLocalStatus(selectPausedLocalTasks(allTasks), EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey());
        campaign.setPauseTemplateChanged(0);
        updateLocalCampaignStatus(campaign, EdmUmailCampaignStatusEnum.SENDING.getKey());
        triggerLocalDispatchQuietly(campaign.getId(), EdmUmailCampaignDispatchTriggerEvent.SOURCE_RESUME);
        return BaseResult.ofSuccess();
    }

    /**
     * 结束活动，远端任务统一取消，本地任务统一终止
     */
    private BaseResult<Void> doStopCampaign(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> allTasks) {
        // UMail已完成任务不可再编辑，结束前先拦截，避免调用取消接口直接报错
        if (hasSendFinishedTask(allTasks)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_FINISHED_CANNOT_STOP);
        }
        if (!isUnsentTimedCampaign(campaign, allTasks)) {
            List<EdmUmailCampaignTask> remoteTasks = allTasks.stream()
                    .filter(this::shouldStopRemoteTask)
                    .collect(Collectors.toList());
            BaseResult<Void> syncResult = syncTaskStatusWithUmail(remoteTasks, EdmUmailSendStatusEnum.CANCELED.getCode());
            if (!syncResult.isSuccess()) {
                return syncResult;
            }
            updateLocalTaskStatus(remoteTasks, EdmUmailSendStatusEnum.CANCELED.getCode());
        }
        stopLocalOnlyTasks(campaign, allTasks, true);
        campaign.setPauseTemplateChanged(0);
        updateLocalCampaignStatus(campaign, EdmUmailCampaignStatusEnum.FINISHED.getKey());
        billingSupportService.settleCampaignBilling(campaign.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 暂停后模板已改动的恢复逻辑
     */
    private BaseResult<Void> resumeCampaignWithTemplateChanged(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> allTasks) {
        List<EdmUmailCampaignTask> remoteTasks = selectNonTerminalRemoteTasks(allTasks);
        BaseResult<Void> syncResult = syncTaskStatusWithUmail(remoteTasks, EdmUmailSendStatusEnum.CANCELED.getCode());
        if (!syncResult.isSuccess()) {
            return syncResult;
        }
        updateLocalTaskStatus(remoteTasks, EdmUmailSendStatusEnum.CANCELED.getCode());

        stopLocalOnlyTasks(campaign, allTasks, true);
        BaseResult<Void> rebuildResult = rebuildRemainingLocalTasks(campaign, allTasks);
        if (!rebuildResult.isSuccess()) {
            return rebuildResult;
        }

        campaign.setPauseTemplateChanged(0);
        updateLocalCampaignStatus(campaign, EdmUmailCampaignStatusEnum.SENDING.getKey());
        triggerLocalDispatchQuietly(campaign.getId(), EdmUmailCampaignDispatchTriggerEvent.SOURCE_RESUME);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询活动全部任务，供暂停/恢复/结束流程复用
     */
    private List<EdmUmailCampaignTask> listCampaignTasks(Long campaignId) {
        return campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTask::getBatchNo, EdmUmailCampaignTask::getId));
    }

    /**
     * 活动操作前先从UMail拉一次最新任务状态，避免只依赖本地快照判断
     */
    private BaseResult<Void> refreshRemoteTaskSnapshot(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return BaseResult.ofSuccess();
        }
        for (EdmUmailCampaignTask task : tasks) {
            if (task == null || task.getUmailTaskId() == null) {
                continue;
            }
            JSONObject taskDetail;
            try {
                taskDetail = edmUmailApiClientService.taskDetail(task.getUmailTaskId());
            } catch (Exception e) {
                log.warn("活动操作前同步UMail任务状态失败: campaignTaskId={}, umailTaskId={}",
                        task.getId(), task.getUmailTaskId(), e);
                return buildUmailSyncFailResult(e);
            }
            Integer remoteSendStatus = resolveRemoteTaskSendStatus(taskDetail);
            if (remoteSendStatus == null) {
                log.warn("UMail任务详情缺少发送状态: campaignTaskId={}, umailTaskId={}",
                        task.getId(), task.getUmailTaskId());
                return BaseResult.ofFail(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
            }
            syncLocalTaskSnapshotByRemoteStatus(task, remoteSendStatus);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 是否为未发送的定时/延迟活动
     */
    private boolean isUnsentTimedCampaign(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks) {
        if (campaign == null) {
            return false;
        }
        boolean timedCampaign = Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())
                || Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey());
        if (!timedCampaign) {
            return false;
        }
        return countTotalSendCount(tasks) <= 0
                && tasks.stream().noneMatch(task -> task != null && task.getUmailTaskId() != null);
    }

    /**
     * 已暂停未发送的定时/延迟活动允许修改发送设置
     */
    private boolean isPausedUnsentTimedCampaign(EdmUmailCampaign campaign) {
        return isPausedCampaign(campaign);
    }

    /**
     * 统计活动累计已发送人数，恢复重建时按此口径跳过
     */
    private int countTotalSendCount(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return 0;
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .mapToInt(task -> task.getSendCount() == null ? 0 : task.getSendCount())
                .sum();
    }

    /**
     * 选出本地仍可继续推进的任务
     */
    private List<EdmUmailCampaignTask> selectActiveLocalTasks(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey()))
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey()))
                .collect(Collectors.toList());
    }

    /**
     * 选出已暂停的本地任务，恢复时统一改回待处理
     */
    private List<EdmUmailCampaignTask> selectPausedLocalTasks(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey()))
                .collect(Collectors.toList());
    }

    /**
     * 选出指定远端发送状态的任务
     */
    private List<EdmUmailCampaignTask> selectRemoteTasksBySendStatus(List<EdmUmailCampaignTask> tasks, Integer sendStatus) {
        if (CollUtil.isEmpty(tasks) || sendStatus == null) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> task.getUmailTaskId() != null)
                .filter(task -> Objects.equals(task.getSendStatus(), sendStatus))
                .collect(Collectors.toList());
    }

    /**
     * 选出全部已创建且仍非终态的远端任务
     */
    private List<EdmUmailCampaignTask> selectNonTerminalRemoteTasks(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> task.getUmailTaskId() != null)
                .filter(task -> !isTerminalTaskSendStatus(task.getSendStatus()))
                .collect(Collectors.toList());
    }

    /**
     * 暂停时仅同步已创建且未终态的UMail任务
     */
    private boolean shouldPauseRemoteTask(EdmUmailCampaignTask task) {
        return task != null
                && task.getUmailTaskId() != null
                && isActiveTaskSendStatus(task.getSendStatus());
    }

    /**
     * 结束时取消全部未终态UMail任务
     */
    private boolean shouldStopRemoteTask(EdmUmailCampaignTask task) {
        return task != null
                && task.getUmailTaskId() != null
                && !isTerminalTaskSendStatus(task.getSendStatus());
    }

    /**
     * 是否存在已发送完成的远端任务
     */
    private boolean hasSendFinishedTask(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return false;
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> task.getUmailTaskId() != null)
                .anyMatch(task -> Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.SEND_FINISHED.getCode()));
    }

    /**
     * 更新本地任务推进状态
     */
    private void updateTaskLocalStatus(List<EdmUmailCampaignTask> tasks, Integer localStatus) {
        if (CollUtil.isEmpty(tasks) || localStatus == null) {
            return;
        }
        for (EdmUmailCampaignTask task : tasks) {
            task.setLocalStatus(localStatus);
            if (Objects.equals(localStatus, EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey())) {
                clearDispatchExceptionInfo(task);
            }
            task.setUpdateTime(new Date());
            campaignTaskMapper.updateById(task);
        }
    }

    /**
     * 停止本地未创建远端任务的记录，并清理已上传的临时资源
     */
    private void stopLocalOnlyTasks(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks, boolean cleanupResources) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        List<EdmUmailCampaignTask> frozenLocalTasks = tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> task.getUmailTaskId() == null)
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey()))
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey()))
                .filter(dispatchSupportService::isTaskQuotaFrozen)
                .collect(Collectors.toList());
        dispatchSupportService.releaseFrozenLocalTaskQuota(campaign, frozenLocalTasks);
        for (EdmUmailCampaignTask task : tasks) {
            if (task == null || task.getUmailTaskId() != null) {
                continue;
            }
            if (Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey())
                    || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey())) {
                continue;
            }
            if (cleanupResources) {
                dispatchSupportService.cleanupRemoteResources(task.getUmailListId(), task.getUmailTplId());
                task.setUmailListId(null);
                task.setUmailTplId(null);
            }
            task.setReservedCost(0L);
            task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.SETTLED.getKey());
            task.setBillingTime(new Date());
            task.setSendStatus(EdmUmailSendStatusEnum.CANCELED.getCode());
            task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey());
            task.setUpdateTime(new Date());
            campaignTaskMapper.updateById(task);
        }
    }

    /**
     * 暂停期间模板改动且无需重跑AB/智能优选时，仅重置待上传模板
     */
    private void resetPausedLocalTasksForTemplateChanged(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        for (EdmUmailCampaignTask task : tasks) {
            if (task == null || task.getUmailTaskId() != null) {
                continue;
            }
            if (!Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey())) {
                continue;
            }
            if (task.getUmailTplId() != null) {
                dispatchSupportService.cleanupRemoteResources(null, task.getUmailTplId());
                task.setUmailTplId(null);
            }
            task.setTemplateSizeKb(null);
            task.setPointsPerMail(null);
            task.setReservedCost(null);
            task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey());
            clearDispatchExceptionInfo(task);
            task.setUpdateTime(new Date());
            campaignTaskMapper.updateById(task);
        }
    }

    /**
     * 模板改动后对剩余未送部分重建本地任务计划
     */
    private BaseResult<Void> rebuildRemainingLocalTasks(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> allTasks) {
        BaseResult<List<EdmUmailCampaignTemplate>> templatesResult = dispatchSupportService.validateAndGetTemplates(campaign);
        if (!templatesResult.isSuccess()) {
            return BaseResult.ofFail(templatesResult.errorCode());
        }
        List<EdmUmailCampaignTask> localTasks = buildRemainingLocalTasks(campaign, allTasks, false);
        if (CollUtil.isEmpty(localTasks)) {
            return BaseResult.ofSuccess();
        }
        BaseResult<Void> freezeResult = freezeLocalTasksWithEstimatedQuota(campaign, templatesResult.getData(), localTasks);
        if (!freezeResult.isSuccess()) {
            return freezeResult;
        }
        try {
            dispatchSupportService.saveLocalTasks(localTasks);
            return BaseResult.ofSuccess();
        } catch (Exception e) {
            dispatchSupportService.releaseFrozenLocalTaskQuota(campaign, localTasks);
            throw e;
        }
    }

    /**
     * 本地任务进入发送链路前，先按预估点数回填并冻结
     */
    private BaseResult<Void> freezeLocalTasksWithEstimatedQuota(EdmUmailCampaign campaign,
                                                                List<EdmUmailCampaignTemplate> templates,
                                                                List<EdmUmailCampaignTask> localTasks) {
        if (CollUtil.isEmpty(localTasks)) {
            return BaseResult.ofSuccess();
        }
        dispatchSupportService.fillLocalTaskEstimatedQuota(localTasks, templates);
        if (!dispatchSupportService.freezeLocalTaskQuota(campaign, localTasks)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_BALANCE_INSUFFICIENT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 按当前活动状态构建剩余待发本地任务，供恢复重建与恢复前预估复用
     */
    private List<EdmUmailCampaignTask> buildRemainingLocalTasks(EdmUmailCampaign campaign,
                                                                List<EdmUmailCampaignTask> allTasks,
                                                                boolean previewOnly) {
        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaign.getId())
                        .orderByAsc(EdmUmailCampaignTemplate::getId));
        if (CollUtil.isEmpty(templates)) {
            return Collections.emptyList();
        }
        List<EdmUmailCampaignGroupMember> allSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaign.getId())
                        .orderByAsc(EdmUmailCampaignGroupMember::getId));
        boolean groupMode = recipientSupportService.hasGroupSnapshots(allSnapshots);
        int sentCount = countTotalSendCount(allTasks);
        int nextBatchNo = resolveNextBatchNo(allTasks);
        List<EdmUmailCampaignTask> localTasks;
        if (EdmUmailYesNoEnum.isYes(campaign.getSmartOptimizeEnabled())) {
            List<EdmUmailCampaignGroupMember> orderedRecipients = groupMode
                    ? recipientSupportService.flattenOrderedGroupMemberMap(
                    recipientSupportService.buildOrderedGroupMemberMap(allSnapshots))
                    : recipientSupportService.distinctMembersByMail(allSnapshots);
            if (sentCount >= orderedRecipients.size()) {
                return Collections.emptyList();
            }
            localTasks = previewOnly
                    ? smartOptimizeSupportService.previewSmartOptimizeInitialLocalTasks(
                    campaign, templates, orderedRecipients, groupMode, nextBatchNo, sentCount)
                    : smartOptimizeSupportService.buildSmartOptimizeInitialLocalTasks(
                    campaign, templates, orderedRecipients, groupMode, nextBatchNo, sentCount);
        } else if (groupMode) {
            LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap =
                    recipientSupportService.buildOrderedGroupMemberMap(allSnapshots);
            Map<Long, Integer> groupStartOffsetMap = new LinkedHashMap<>();
            LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> remainingGroupMemberMap =
                    buildRemainingGroupMemberMap(orderedGroupMemberMap, sentCount, groupStartOffsetMap);
            localTasks = dispatchSupportService.buildLocalTaskPlansForGroupMode(
                    campaign, templates, remainingGroupMemberMap, groupStartOffsetMap,
                    EdmUmailYesNoEnum.isYes(campaign.getAbEnabled()), nextBatchNo);
        } else {
            List<EdmUmailCampaignGroupMember> orderedRecipients = recipientSupportService.distinctMembersByMail(allSnapshots);
            if (sentCount >= orderedRecipients.size()) {
                return Collections.emptyList();
            }
            localTasks = dispatchSupportService.buildLocalTaskPlansForRecipientMode(
                    campaign, templates, new ArrayList<>(orderedRecipients.subList(sentCount, orderedRecipients.size())),
                    EdmUmailYesNoEnum.isYes(campaign.getAbEnabled()), nextBatchNo, sentCount);
        }
        return localTasks == null ? Collections.emptyList() : localTasks;
    }

    /**
     * 从客群顺序列表中截掉已发送人数，并保留每个客群的起始偏移
     */
    private LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> buildRemainingGroupMemberMap(
            LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap,
            int sentCount, Map<Long, Integer> groupStartOffsetMap) {
        LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> remainingGroupMemberMap = new LinkedHashMap<>();
        int remainingSkip = Math.max(sentCount, 0);
        for (Map.Entry<Long, List<EdmUmailCampaignGroupMember>> entry : orderedGroupMemberMap.entrySet()) {
            Long groupId = entry.getKey();
            List<EdmUmailCampaignGroupMember> members = entry.getValue();
            if (CollUtil.isEmpty(members)) {
                continue;
            }
            int startIndex = 0;
            if (remainingSkip > 0) {
                startIndex = Math.min(remainingSkip, members.size());
                remainingSkip -= startIndex;
            }
            if (startIndex >= members.size()) {
                continue;
            }
            groupStartOffsetMap.put(groupId, startIndex);
            remainingGroupMemberMap.put(groupId, new ArrayList<>(members.subList(startIndex, members.size())));
        }
        return remainingGroupMemberMap;
    }

    /**
     * 生成活动重建后的批次号，避免与历史批次冲突
     */
    private int resolveNextBatchNo(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return 1;
        }
        return tasks.stream()
                .map(EdmUmailCampaignTask::getBatchNo)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;
    }

    /**
     * 构建客群模式任务切片的起始偏移
     */
    private Map<Long, Integer> buildGroupStartOffsetMap(LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap) {
        Map<Long, Integer> groupStartOffsetMap = new LinkedHashMap<>();
        if (orderedGroupMemberMap == null || orderedGroupMemberMap.isEmpty()) {
            return groupStartOffsetMap;
        }
        orderedGroupMemberMap.keySet().forEach(groupId -> groupStartOffsetMap.put(groupId, 0));
        return groupStartOffsetMap;
    }

    /**
     * 触发一次本地任务分发，失败时等待定时任务兜底
     */
    private void triggerLocalDispatchQuietly(Long campaignId, String source) {
        if (campaignId == null) {
            return;
        }
        try {
            applicationEventPublisher.publishEvent(new EdmUmailCampaignDispatchTriggerEvent(campaignId, source));
        } catch (Exception e) {
            log.warn("发布本地任务分发事件失败，等待定时任务继续推进: campaignId={}, source={}",
                    campaignId, source, e);
        }
    }

    /**
     * 是否终态任务
     */
    private boolean isTerminalTaskSendStatus(Integer sendStatus) {
        return Objects.equals(sendStatus, 3)
                || Objects.equals(sendStatus, 4)
                || Objects.equals(sendStatus, -3)
                || Objects.equals(sendStatus, -4);
    }

    /**
     * UMail远端活跃态判断，暂停时仅同步这些状态
     */
    private boolean isActiveTaskSendStatus(Integer sendStatus) {
        return Objects.equals(sendStatus, EdmUmailSendStatusEnum.WAIT_SEND.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.WAIT_START_SEND.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.SENDING.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.NOT_SEND.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.WAIT_STORAGE_START.getCode());
    }

    /**
     * 提取UMail任务发送状态，兼容不同字段命名
     */
    private Integer resolveRemoteTaskSendStatus(JSONObject taskDetail) {
        if (taskDetail == null) {
            return null;
        }
        Integer sendStatus = taskDetail.getInteger("send_status");
        if (sendStatus == null) {
            sendStatus = taskDetail.getInteger("send_satus");
        }
        if (sendStatus == null) {
            sendStatus = taskDetail.getInteger("status");
        }
        return sendStatus;
    }

    /**
     * 按远端状态刷新本地任务快照，确保后续操作建立在最新事实之上
     */
    private void syncLocalTaskSnapshotByRemoteStatus(EdmUmailCampaignTask task, Integer remoteSendStatus) {
        if (task == null || remoteSendStatus == null) {
            return;
        }
        Integer originalSendStatus = task.getSendStatus();
        Integer originalLocalStatus = task.getLocalStatus();
        task.setSendStatus(remoteSendStatus);
        Integer targetLocalStatus = resolveLocalTaskStatusBySendStatus(remoteSendStatus);
        if (targetLocalStatus != null) {
            task.setLocalStatus(targetLocalStatus);
        }
        if (Objects.equals(originalSendStatus, task.getSendStatus())
                && Objects.equals(originalLocalStatus, task.getLocalStatus())) {
            return;
        }
        task.setUpdateTime(new Date());
        campaignTaskMapper.updateById(task);
    }

    /**
     * 将远端发送状态映射为本地任务推进状态
     */
    private Integer resolveLocalTaskStatusBySendStatus(Integer sendStatus) {
        if (Objects.equals(sendStatus, EdmUmailSendStatusEnum.PAUSED.getCode())) {
            return EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey();
        }
        if (Objects.equals(sendStatus, EdmUmailSendStatusEnum.SEND_FINISHED.getCode())) {
            return EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey();
        }
        if (Objects.equals(sendStatus, EdmUmailSendStatusEnum.TASK_STOPPED.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.CANCELED.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.SEND_ERROR.getCode())) {
            return EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey();
        }
        return null;
    }

    /**
     * 先同步UMail，全部成功后才允许更新本地状态
     * 同步过程中若中途失败，会尽力将已成功同步的任务回滚到原状态，避免本地与UMail继续扩大偏差
     */
    private BaseResult<Void> syncTaskStatusWithUmail(List<EdmUmailCampaignTask> tasks, Integer targetSendStatus) {
        if (CollUtil.isEmpty(tasks) || targetSendStatus == null) {
            return BaseResult.ofSuccess();
        }
        List<EdmUmailCampaignTask> syncedTasks = new ArrayList<>();
        Map<Long, EdmUmailCampaign> campaignCache = new HashMap<>();
        Map<Long, EdmUmailCampaignTemplate> templateCache = new HashMap<>();
        Map<Long, EdmUmailSendTaskParam> sendTaskParamCache = new HashMap<>();
        for (EdmUmailCampaignTask task : tasks) {
            if (task.getUmailTaskId() == null) {
                continue;
            }
            try {
                editUmailTask(task, targetSendStatus, null, campaignCache, templateCache, sendTaskParamCache);
                syncedTasks.add(task);
            } catch (Exception e) {
                rollbackUmailTaskStatus(syncedTasks);
                log.warn("UMail任务状态同步失败: taskId={}, targetSendStatus={}", task.getUmailTaskId(), targetSendStatus, e);
                return buildUmailSyncFailResult(e);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * UMail批量同步失败后，尽力回滚已成功同步的任务状态
     */
    private void rollbackUmailTaskStatus(List<EdmUmailCampaignTask> syncedTasks) {
        if (CollUtil.isEmpty(syncedTasks)) {
            return;
        }
        Map<Long, EdmUmailCampaign> campaignCache = new HashMap<>();
        Map<Long, EdmUmailCampaignTemplate> templateCache = new HashMap<>();
        Map<Long, EdmUmailSendTaskParam> sendTaskParamCache = new HashMap<>();
        for (int i = syncedTasks.size() - 1; i >= 0; i--) {
            EdmUmailCampaignTask task = syncedTasks.get(i);
            if (task == null || task.getUmailTaskId() == null || task.getSendStatus() == null) {
                continue;
            }
            try {
                editUmailTask(task, task.getSendStatus(), null, campaignCache, templateCache, sendTaskParamCache);
            } catch (Exception e) {
                log.warn("UMail任务状态回滚失败: taskId={}, rollbackSendStatus={}", task.getUmailTaskId(), task.getSendStatus(), e);
            }
        }
    }

    /**
     * 按活动/模板当前配置补齐 UMail 编辑任务所需参数
     */
    private void editUmailTask(EdmUmailCampaignTask task, Integer sendStatus, Date sendTime,
                               Map<Long, EdmUmailCampaign> campaignCache,
                               Map<Long, EdmUmailCampaignTemplate> templateCache,
                               Map<Long, EdmUmailSendTaskParam> sendTaskParamCache) {
        EdmUmailCampaign campaign = getTaskCampaign(task, campaignCache);
        EdmUmailCampaignTemplate template = getTaskTemplate(task, templateCache);
        EdmUmailSendTaskParam sendTaskParam = getTaskSendTaskParam(campaign, sendTaskParamCache);
        edmUmailApiClientService.taskEdit(task.getUmailTaskId(), task.getUmailTplId(), task.getUmailListId(),
                campaign, sendTaskParam, template.getSenderName(), template.getReplyAddress(), sendStatus, sendTime);
    }

    private EdmUmailCampaign getTaskCampaign(EdmUmailCampaignTask task, Map<Long, EdmUmailCampaign> campaignCache) {
        Long campaignId = task.getCampaignId();
        EdmUmailCampaign campaign = campaignCache.get(campaignId);
        if (campaign == null) {
            campaign = baseMapper.selectById(campaignId);
            if (campaign == null) {
                throw new ServiceException(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
            }
            campaignCache.put(campaignId, campaign);
        }
        return campaign;
    }

    private EdmUmailCampaignTemplate getTaskTemplate(EdmUmailCampaignTask task,
                                                     Map<Long, EdmUmailCampaignTemplate> templateCache) {
        Long templateId = task.getTemplateId();
        EdmUmailCampaignTemplate template = templateCache.get(templateId);
        if (template == null) {
            template = campaignTemplateMapper.selectById(templateId);
            if (template == null) {
                throw new ServiceException(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
            }
            templateCache.put(templateId, template);
        }
        return template;
    }

    private EdmUmailSendTaskParam getTaskSendTaskParam(EdmUmailCampaign campaign,
                                                       Map<Long, EdmUmailSendTaskParam> sendTaskParamCache) {
        Long campaignId = campaign.getId();
        EdmUmailSendTaskParam sendTaskParam = sendTaskParamCache.get(campaignId);
        if (sendTaskParam == null) {
            BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = dispatchSupportService.buildSendTaskParam(campaign);
            if (!sendTaskParamResult.isSuccess()) {
                throw new ServiceException(sendTaskParamResult.errorCode());
            }
            sendTaskParam = sendTaskParamResult.getData();
            sendTaskParamCache.put(campaignId, sendTaskParam);
        }
        return sendTaskParam;
    }

    /**
     * 本地任务状态落库
     */
    private void updateLocalTaskStatus(List<EdmUmailCampaignTask> tasks, Integer targetSendStatus) {
        if (CollUtil.isEmpty(tasks) || targetSendStatus == null) {
            return;
        }
        for (EdmUmailCampaignTask task : tasks) {
            task.setSendStatus(targetSendStatus);
            Integer targetLocalStatus = resolveLocalTaskStatusBySendStatus(targetSendStatus);
            if (targetLocalStatus != null) {
                task.setLocalStatus(targetLocalStatus);
            }
            task.setUpdateTime(new Date());
            campaignTaskMapper.updateById(task);
        }
    }

    /**
     * 本地活动状态落库
     */
    private void updateLocalCampaignStatus(EdmUmailCampaign campaign, Integer targetStatus) {
        campaign.setStatus(targetStatus);
        Long currentUserId = resolveCurrentUserId();
        if (currentUserId != null) {
            campaign.setUpdateBy(currentUserId);
        }
        campaign.setUpdateTime(new Date());
        if (Objects.equals(targetStatus, EdmUmailCampaignStatusEnum.FINISHED.getKey())) {
            campaign.setEndTime(new Date());
        } else {
            campaign.setEndTime(null);
        }
        baseMapper.updateById(campaign);
    }

    /**
     * 恢复发送前清理历史异常次数，避免修复后仍受旧异常影响
     */
    private void clearDispatchExceptionInfo(EdmUmailCampaignTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        Date updateTime = new Date();
        task.setDispatchExceptionCount(0);
        task.setDispatchErrorMsg(null);
        task.setUpdateTime(updateTime);
        campaignTaskMapper.clearDispatchExceptionInfo(task.getId(), updateTime);
    }

    /**
     * 定时任务触发的系统操作可能没有登录态，需兼容空用户
     */
    private Long resolveCurrentUserId() {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            return user == null ? null : user.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * UMail同步失败时转换为统一返回
     */
    private BaseResult<Void> buildUmailSyncFailResult(Exception e) {
        if (e instanceof ServiceException serviceException) {
            return BaseResult.ofFail(serviceException.getResultCode());
        }
        return BaseResult.ofFail(EdmUmailErrorCode.UMAIL_API_ERROR);
    }

    /**
     * 收件人分页查询（发送数弹窗）
     */
    public BaseResult<Page<EdmUmailCampaignRecipientPageResp>> getRecipientPage(Long campaignId, EdmUmailCampaignRecipientPageReq req) {
        EdmUmailCampaign campaign = baseMapper.selectById(campaignId);
        if (Objects.isNull(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignViewPermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        Page<EdmUmailCampaignGroupMember> page = new Page<>(req.getPageNum(), req.getPageSize());
        LambdaQueryWrapper<EdmUmailCampaignGroupMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
                .like(StrUtil.isNotBlank(req.getKeyword()), EdmUmailCampaignGroupMember::getMail, req.getKeyword())
                .in(CollUtil.isNotEmpty(req.getSourceList()), EdmUmailCampaignGroupMember::getSource, req.getSourceList())
                .orderByAsc(EdmUmailCampaignGroupMember::getId);
        Page<EdmUmailCampaignGroupMember> memberPage = groupSnapshotMapper.selectPage(page, wrapper);

        // 转换为弹窗响应对象
        Page<EdmUmailCampaignRecipientPageResp> respPage = new Page<>(memberPage.getCurrent(), memberPage.getSize(), memberPage.getTotal());
        List<EdmUmailCampaignRecipientPageResp> respList = memberPage.getRecords().stream().map(m -> {
            EdmUmailCampaignRecipientPageResp resp = new EdmUmailCampaignRecipientPageResp();
            resp.setMail(m.getMail());
            resp.setSource(m.getSource());
            EdmUmailCustomerSourceEnum sourceEnum = EdmUmailCustomerSourceEnum.getByKey(m.getSource());
            resp.setSourceDesc(sourceEnum != null ? sourceEnum.getDesc() : null);
            return resp;
        }).collect(Collectors.toList());
        respPage.setRecords(respList);
        return BaseResult.ofSuccess(respPage);
    }

    /**
     * 测试邮件发送
     * 取第一个模板，发送到测试邮箱
     */
    public BaseResult<Void> testSend(Long campaignId, List<String> testEmails) {
        if (CollUtil.isEmpty(testEmails) || testEmails.size() > 5) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEST_EMAIL_EXCEED);
        }
        for (String testEmail : testEmails) {
            if (!Validator.isEmail(testEmail)) {
                return BaseResult.ofFail(EdmUmailErrorCode.GROUP_EMAIL_FORMAT_ERROR);
            }
        }

        EdmUmailCampaign campaign = baseMapper.selectById(campaignId);
        if (Objects.isNull(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }

        // 测试时强制使用系统域名和系统账号发送
        campaign.setDomainType(EdmUmailDomainTypeEnum.SYSTEM.getKey());
        campaign.setDomainScope(EdmUmailDomainScopeEnum.ALL.getKey());
        campaign.setAccountScope(EdmUmailAccountScopeEnum.ALL.getKey());

        BaseResult<Void> accessResult = validateCampaignOperatePermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }

        // 禁止使用正式收件人邮箱发送测试邮件
        List<EdmUmailCampaignGroupMember> recipientSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
                        .in(EdmUmailCampaignGroupMember::getMail, testEmails));
        if (CollUtil.isNotEmpty(recipientSnapshots)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEST_EMAIL_FORBIDDEN);
        }

        // 查询第一个模板
        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTemplate::getId)
                        .last("LIMIT 1"));
        if (CollUtil.isEmpty(templates)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
        }
        EdmUmailCampaignTemplate template = templates.get(0);

        BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = dispatchSupportService.buildSendTaskParam(campaign);
        if (!sendTaskParamResult.isSuccess()) {
            return BaseResult.ofFail(sendTaskParamResult.errorCode());
        }

        List<EdmUmailCampaignVariableConfig> variableConfigs = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getId()));
        variableConfigs = EdmUmailTemplateVariableSupport.supplementCampaignVariableConfigs(
                template.getSubject(), template.getContent(), variableConfigs);

        // 创建临时联系人分类
        String testListName = "test_" + campaign.getName() + "_" + System.currentTimeMillis();
        Long umailListId = edmUmailApiClientService.mailListAdd(testListName);
        if (CollUtil.isNotEmpty(variableConfigs)) {
            dispatchSupportService.importRecipientsWithVariables(
                    umailListId, buildTestRecipientMembers(testEmails), variableConfigs, template.getSenderName());
        } else {
            edmUmailApiClientService.mailListAddAddress(umailListId, testEmails);
        }

        // 上传模板前统一规范图片宽高写法，避免UMail对width/height属性兼容异常
        String subject = StrUtil.isNotBlank(template.getSubject()) ? template.getSubject() : campaign.getName();
        String content = template.getContent();
        if (CollUtil.isNotEmpty(variableConfigs)) {
            subject = recipientSupportService.replaceVariablePlaceholders(subject, variableConfigs);
            content = recipientSupportService.replaceVariablePlaceholders(content, variableConfigs);
        }
        content = dispatchSupportService.normalizeTemplateHtmlForUmail(content);
        Long umailTplId = edmUmailApiClientService.templateAdd(template.getName(), subject, content);
        List<BizFileResp> attachmentFiles = dispatchSupportService.resolveTemplateAttachmentFiles(
                template.getId(), template.getTemplateId());
//        dispatchSupportService.uploadTemplateAttachments(umailTplId, attachmentFiles);
        // 等待模板检测和大小统计完成（无论是否有附件，UMail 都需要异步审核模板）
        edmUmailApiClientService.waitTemplateStatusReady(umailTplId);

        // 发送测试任务（立即发送）
        edmUmailApiClientService.taskAdd(
                testListName, umailTplId, umailListId, campaign,
                sendTaskParamResult.getData(),
                template.getSenderName(), template.getReplyAddress(), 2, null);

        log.info("测试邮件发送成功: campaignId={}, 收件人={}", campaignId, testEmails);
        return BaseResult.ofSuccess();
    }

    /**
     * 测试邮件仅校验投递链路，变量按当前模板配置占位上传，未提供的收件人字段保持为空
     */
    private List<EdmUmailCampaignGroupMember> buildTestRecipientMembers(List<String> testEmails) {
        List<EdmUmailCampaignGroupMember> members = new ArrayList<>();
        if (CollUtil.isEmpty(testEmails)) {
            return members;
        }
        for (String testEmail : testEmails) {
            String email = StrUtil.trim(testEmail);
            if (StrUtil.isBlank(email)) {
                continue;
            }
            EdmUmailCampaignGroupMember member = new EdmUmailCampaignGroupMember();
            member.setId(IdWorker.getId());
            member.setMail(email);
            members.add(member);
        }
        return recipientSupportService.distinctMembersByMail(members);
    }

    /**
     * 恢复前先为仍需继续推进的本地任务补冻结额度
     */
    private BaseResult<Void> freezePendingLocalTasksOnResume(EdmUmailCampaign campaign,
                                                             List<EdmUmailCampaignTask> allTasks) {
        List<EdmUmailCampaignTask> pendingLocalTasks = listPendingLocalTasksForResume(allTasks);
        if (CollUtil.isEmpty(pendingLocalTasks)) {
            return BaseResult.ofSuccess();
        }
        BaseResult<List<EdmUmailCampaignTemplate>> templatesResult = dispatchSupportService.validateAndGetTemplates(campaign);
        if (!templatesResult.isSuccess()) {
            return BaseResult.ofFail(templatesResult.errorCode());
        }
        dispatchSupportService.fillLocalTaskEstimatedQuota(pendingLocalTasks, templatesResult.getData());
        if (!dispatchSupportService.freezeLocalTaskQuota(campaign, pendingLocalTasks)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_BALANCE_INSUFFICIENT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 恢复时仅统计本地未建远端任务且尚未冻结的任务
     */
    private List<EdmUmailCampaignTask> listPendingLocalTasksForResume(List<EdmUmailCampaignTask> allTasks) {
        if (CollUtil.isEmpty(allTasks)) {
            return Collections.emptyList();
        }
        return allTasks.stream()
                .filter(this::needFreezeQuotaOnResume)
                .collect(Collectors.toList());
    }

    /**
     * 判断任务在恢复后是否还需要补冻结额度
     */
    private boolean needFreezeQuotaOnResume(EdmUmailCampaignTask task) {
        return task != null
                && task.getUmailTaskId() == null
                && !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey())
                && !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey())
                && !dispatchSupportService.isTaskQuotaFrozen(task);
    }

    /**
     * 已暂停状态下只允许修改模板正文
     */
    private BaseResult<Void> updatePausedCampaign(EdmUmailCampaign campaign, EdmUmailCampaignContentEditReq req) {
        List<EdmUmailCampaignTemplateReq> templates = req == null ? Collections.emptyList() : req.getTemplates();
        if (CollUtil.isEmpty(templates)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
        }
        List<EdmUmailCampaignTemplate> currentTemplates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaign.getId()));
        if (CollUtil.isEmpty(currentTemplates) || currentTemplates.size() != templates.size()) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }

        Map<Long, EdmUmailCampaignTemplate> templateMap = currentTemplates.stream()
                .collect(Collectors.toMap(EdmUmailCampaignTemplate::getId, template -> template));
        List<Long> templateIds = currentTemplates.stream()
                .map(EdmUmailCampaignTemplate::getId)
                .collect(Collectors.toList());
        List<EdmUmailCampaignVariableConfig> currentVariables = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .in(EdmUmailCampaignVariableConfig::getTemplateId, templateIds));
        Map<Long, List<EdmUmailCampaignVariableConfig>> variableMap = currentVariables.stream()
                .collect(Collectors.groupingBy(EdmUmailCampaignVariableConfig::getTemplateId));
        Set<Long> requestTemplateIds = new HashSet<>();

        for (EdmUmailCampaignTemplateReq templateReq : templates) {
            if (templateReq == null || templateReq.getId() == null) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_RECORD_ID_REQUIRED);
            }
            EdmUmailCampaignTemplate currentTemplate = templateMap.get(templateReq.getId());
            if (currentTemplate == null || !requestTemplateIds.add(templateReq.getId())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_RECORD_INVALID);
            }
            if (!Objects.equals(StrUtil.trim(templateReq.getName()), currentTemplate.getName())
                    || !Objects.equals(StrUtil.trim(templateReq.getSubject()), currentTemplate.getSubject())
                    || !Objects.equals(StrUtil.trim(templateReq.getSenderName()), currentTemplate.getSenderName())
                    || !Objects.equals(StrUtil.trim(templateReq.getReplyAddress()), currentTemplate.getReplyAddress())
                    || !Objects.equals(resolveTemplateSourceId(templateReq), currentTemplate.getTemplateId())
                    || !Objects.equals(templateReq.getAbSendRatio(), currentTemplate.getAbSendRatio())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
            }
            if (!Objects.equals(currentTemplate.getContent(), templateReq.getContent())) {
                currentTemplate.setContent(templateReq.getContent());
                campaignTemplateMapper.updateById(currentTemplate);
                campaign.setPauseTemplateChanged(1);
            }
        }

        if (requestTemplateIds.size() != currentTemplates.size()) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        touchCampaign(campaign);
        return BaseResult.ofSuccess();
    }

    /**
     * 三步保存统一入口
     */
    private BaseResult<EdmUmailCampaignDetailResp> saveCampaign(EdmUmailCampaignSaveReq req) {
        if (req == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (countSaveStep(req) <= 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SAVE_STEP_EMPTY);
        }
        EdmUmailCampaignOperationTypeEnum operationType = EdmUmailCampaignOperationTypeEnum.getByKey(req.getOperationType());
        if (operationType == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_OPERATION_ERROR);
        }

        EdmUmailCampaign campaign = null;
        boolean persistedInCurrentRequest = false;
        if (req.getId() != null) {
            BaseResult<EdmUmailCampaign> loadResult = loadCampaignForSave(req.getId());
            if (!loadResult.isSuccess()) {
                return BaseResult.ofFail(loadResult.errorCode());
            }
            campaign = loadResult.getData();
            BaseResult<Void> pausedValidateResult = validatePausedSaveReq(campaign, req);
            if (!pausedValidateResult.isSuccess()) {
                return BaseResult.ofFail(pausedValidateResult.errorCode());
            }
        }

        boolean draft = !shouldAutoSend(req) && isDraftSave(req);
        if (req.getBasicInfo() != null) {
            normalizeBasicInfoReq(req.getBasicInfo());
            BaseResult<Void> basicValidateResult = validateBasicInfoReq(req.getBasicInfo(), operationType);
            if (!basicValidateResult.isSuccess()) {
                return BaseResult.ofFail(basicValidateResult.errorCode());
            }
            req.getBasicInfo().setCampaignRecipientReqs(loadCustomRecipients(req.getBasicInfo(), SecurityUtil.getUser(), operationType, req.getId()));
            BaseResult<Void> customRecipientValidateResult = validateCustomRecipients(req.getBasicInfo().getCampaignRecipientReqs());
            if (!customRecipientValidateResult.isSuccess()) {
                return BaseResult.ofFail(customRecipientValidateResult.errorCode());
            }
            campaign = saveBasicInfo(campaign, req.getBasicInfo());
            persistedInCurrentRequest = true;
        }

        if (req.getContentEdit() != null) {
            BaseResult<EdmUmailCampaign> basicSavedResult = validateBasicInfoSaved(req.getId(), campaign, false);
            if (!basicSavedResult.isSuccess()) {
                return copyFailOrThrow(basicSavedResult, persistedInCurrentRequest);
            }
            campaign = basicSavedResult.getData();
            normalizeContentEditReq(req.getContentEdit());
            normalizeInsertContentEditReq(req.getId(), req.getContentEdit());
            if (isPausedCampaign(campaign)) {
                BaseResult<Void> pausedUpdateResult = updatePausedCampaign(campaign, req.getContentEdit());
                if (!pausedUpdateResult.isSuccess()) {
                    return copyFailOrThrow(pausedUpdateResult, true);
                }
                persistedInCurrentRequest = true;
            } else {
                BaseResult<Void> contentValidateResult = validateContentEditReq(
                        campaign.getId(), req.getContentEdit(), campaign.getAbEnabled(), draft);
                if (!contentValidateResult.isSuccess()) {
                    return copyFailOrThrow(contentValidateResult, persistedInCurrentRequest);
                }
                saveContentEdit(campaign, req.getContentEdit());
                persistedInCurrentRequest = true;
            }
        }

        if (req.getSendSetting() != null) {
            BaseResult<EdmUmailCampaign> basicSavedResult = validateBasicInfoSaved(req.getId(), campaign, true);
            if (!basicSavedResult.isSuccess()) {
                return copyFailOrThrow(basicSavedResult, persistedInCurrentRequest);
            }
            campaign = basicSavedResult.getData();
//            BaseResult<Void> contentSavedResult = validateContentEditSaved(campaign.getId());
//            if (!contentSavedResult.isSuccess()) {
//                return copyFailOrThrow(contentSavedResult, persistedInCurrentRequest);
//            }
            sendSettingSupportService.normalizeSendSettingReq(req.getSendSetting(), campaign.getAbEnabled());
            // 保存态允许先落库发送设置，严格发送校验统一收口到发送/启动/恢复链路。
            if (shouldStrictValidateSendSettingOnSave(req)) {
                BaseResult<Void> sendAccountValidateResult = sendSettingSupportService.validateSendAccountConfig(
                        req.getSendSetting(), false);
                if (!sendAccountValidateResult.isSuccess()) {
                    return copyFailOrThrow(sendAccountValidateResult, persistedInCurrentRequest);
                }
                BaseResult<Void> sendSettingValidateResult = sendSettingSupportService.validateSendSettingConfig(
                        req.getSendSetting(), campaign.getAbEnabled(), false);
                if (!sendSettingValidateResult.isSuccess()) {
                    return copyFailOrThrow(sendSettingValidateResult, persistedInCurrentRequest);
                }
                BaseResult<EdmUmailSendTaskParam> sendTaskParamResult =
                        dispatchSupportService.buildSendTaskParam(req.getSendSetting());
                if (!sendTaskParamResult.isSuccess()) {
                    return copyFailOrThrow(sendTaskParamResult, persistedInCurrentRequest);
                }
            }
            saveSendSetting(campaign, req.getSendSetting());
        }

        return buildCampaignSaveResult(campaign, req);
    }

    /**
     * 统计本次保存的步骤数量
     */
    private int countSaveStep(EdmUmailCampaignSaveReq req) {
        int stepCount = 0;
        if (req == null) {
            return stepCount;
        }
        if (req.getBasicInfo() != null) {
            stepCount++;
        }
        if (req.getContentEdit() != null) {
            stepCount++;
        }
        if (req.getSendSetting() != null) {
            stepCount++;
        }
        return stepCount;
    }

    /**
     * 查询并校验活动是否允许继续保存
     */
    private BaseResult<EdmUmailCampaign> loadCampaignForSave(Long campaignId) {
        EdmUmailCampaign campaign = baseMapper.selectById(campaignId);
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignOperatePermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        if (!Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.DRAFT.getKey())
                && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        return BaseResult.ofSuccess(campaign);
    }

    /**
     * 已暂停活动仅允许修改正文；未发送的定时/延迟活动允许重设发送时间
     */
    private BaseResult<Void> validatePausedSaveReq(EdmUmailCampaign campaign, EdmUmailCampaignSaveReq req) {
        if (!isPausedCampaign(campaign)) {
            return BaseResult.ofSuccess();
        }
        if (req.getBasicInfo() != null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        if (req.getSendSetting() != null && !isPausedUnsentTimedCampaign(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 初始化新活动主表
     */
    private EdmUmailCampaign buildNewCampaign() {
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmUmailCampaign campaign = new EdmUmailCampaign();
        campaign.setId(IdWorker.getId());
        GeneratorCodeParamVo codeParam = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.EDM_UMAIL_CAMPAIGN,
                BizSourceBillTypeEnum.EDM_UMAIL_CAMPAIGN,
                campaign.getId(),
                null,
                user.getOrgId(),
                user.getTenantId());
        campaign.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(codeParam));
        campaign.setStatus(EdmUmailCampaignStatusEnum.DRAFT.getKey());
        campaign.setOrgId(user.getOrgId());
        campaign.setTenantId(user.getTenantId());
        campaign.setCreateBy(user.getUserId());
        campaign.setCreateTime(new Date());
        return campaign;
    }

    /**
     * 初始化活动统计记录
     */
    private void initCampaignStat(Long campaignId, Long tenantId) {
        EdmUmailCampaignStat campaignStat = new EdmUmailCampaignStat();
        campaignStat.setCampaignId(campaignId);
        campaignStat.setCreateTime(new Date());
        campaignStat.setTenantId(tenantId);
        campaignStatMapper.insert(campaignStat);
    }

    /**
     * 保存基本信息并重建快照
     */
    private EdmUmailCampaign saveBasicInfo(EdmUmailCampaign campaign, EdmUmailCampaignBasicInfoReq req) {
        boolean newCampaign = campaign == null || campaign.getId() == null;
        Integer oldRecipientType = newCampaign ? null : campaign.getRecipientType();
        if (newCampaign) {
            campaign = buildNewCampaign();
        }
        fillCampaignBasicInfo(campaign, req);
        if (newCampaign) {
            baseMapper.insert(campaign);
            initCampaignStat(campaign.getId(), campaign.getTenantId());
        } else {
            touchCampaign(campaign);
        }
        recipientSupportService.rebuildSnapshot(campaign, req, oldRecipientType);
        return campaign;
    }

    /**
     * 保存内容编辑
     */
    private void saveContentEdit(EdmUmailCampaign campaign, EdmUmailCampaignContentEditReq req) {
        dispatchSupportService.saveOrUpdateTemplates(
                campaign.getId(),
                req.getTemplates() == null ? Collections.emptyList() : req.getTemplates(),
                SecurityUtil.getSimpleUser());
        touchCampaign(campaign);
    }

    /**
     * 保存发送设置
     */
    private void saveSendSetting(EdmUmailCampaign campaign, EdmUmailCampaignSendSettingReq req) {
        sendSettingSupportService.fillCampaignSendSetting(campaign, req);
        if (isPausedUnsentTimedCampaign(campaign)
                && Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            campaign.setSendTime(null);
            campaign.setSendTime(dispatchSupportService.resolveTaskSendTime(campaign));
        }
        touchCampaign(campaign);
        campaignDomainMapper.physicalDeleteByCampaignIds(Collections.singletonList(campaign.getId()));
        campaignAccountMapper.physicalDeleteByCampaignIds(Collections.singletonList(campaign.getId()));
        dispatchSupportService.saveDomains(campaign.getId(), campaign.getTenantId(), req);
        dispatchSupportService.saveAccounts(campaign.getId(), campaign.getTenantId(), req);
    }

    /**
     * 校验活动名称
     */
    private BaseResult<Void> validateCampaignName(String name) {
        if (StrUtil.isBlank(name)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NAME_EMPTY);
        }
        if (name.length() > 20) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NAME_LENGTH_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验自定义收件人邮箱格式
     */
    private BaseResult<Void> validateCustomRecipients(List<EdmUmailCampaignRecipientReq> customRecipients) {
        if (CollUtil.isEmpty(customRecipients)) {
            return BaseResult.ofSuccess();
        }
        for (EdmUmailCampaignRecipientReq recipient : customRecipients) {
            if (recipient == null || StrUtil.isBlank(recipient.getMail())) {
                continue;
            }
            if (!Validator.isEmail(recipient.getMail())) {
                return BaseResult.ofFail(EdmUmailErrorCode.GROUP_EMAIL_FORMAT_ERROR);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 规范化基本信息请求
     */
    private void normalizeBasicInfoReq(EdmUmailCampaignBasicInfoReq req) {
        if (req == null) {
            return;
        }
        req.setName(StrUtil.trim(req.getName()));
        req.setAbEnabled(EdmUmailYesNoEnum.normalize(req.getAbEnabled()));
        req.setCampaignRecipientReqs(Collections.emptyList());
    }

    /**
     * 规范化内容编辑请求
     */
    private void normalizeContentEditReq(EdmUmailCampaignContentEditReq req) {
        if (req == null || CollUtil.isEmpty(req.getTemplates())) {
            return;
        }
        for (EdmUmailCampaignTemplateReq template : req.getTemplates()) {
            if (template == null) {
                continue;
            }
            template.setName(StrUtil.trim(template.getName()));
            template.setSubject(StrUtil.trim(template.getSubject()));
            template.setSenderName(StrUtil.trim(template.getSenderName()));
            template.setReplyAddress(StrUtil.trim(template.getReplyAddress()));
            if (CollUtil.isEmpty(template.getVariables())) {
                continue;
            }
            for (EdmUmailCampaignVariableReq variable : template.getVariables()) {
                if (variable == null) {
                    continue;
                }
                variable.setName(StrUtil.trim(variable.getName()));
                variable.setCode(StrUtil.trim(variable.getCode()));
            }
        }
    }

    /**
     * 新增/复制新增活动时，兼容前端回传来源活动的模板记录ID：
     * 1. 若未显式传来源模板ID，则将旧记录ID回填到templateId
     * 2. 清空模板记录ID，避免被识别为当前活动下的已存在模板
     */
    private void normalizeInsertContentEditReq(Long reqCampaignId, EdmUmailCampaignContentEditReq req) {
        if (reqCampaignId != null || req == null || CollUtil.isEmpty(req.getTemplates())) {
            return;
        }
        for (EdmUmailCampaignTemplateReq template : req.getTemplates()) {
            if (template == null || template.getId() == null) {
                continue;
            }
            if (template.getTemplateId() == null) {
                template.setTemplateId(template.getId());
            }
            template.setId(null);
        }
    }

    /**
     * 校验基本信息步骤
     */
    private BaseResult<Void> validateBasicInfoReq(EdmUmailCampaignBasicInfoReq req,
                                                  EdmUmailCampaignOperationTypeEnum operationType) {
        BaseResult<Void> nameResult = validateCampaignName(req.getName());
        if (!nameResult.isSuccess()) {
            return nameResult;
        }
        return recipientSupportService.validateCampaignTargetSelection(req, operationType);
    }

    /**
     * 解析收件人后补充校验
     */
    private BaseResult<Void> validateLoadedRecipients(EdmUmailCampaignBasicInfoReq req,
                                                      EdmUmailCampaignOperationTypeEnum operationType) {
        if (!Objects.equals(operationType, EdmUmailCampaignOperationTypeEnum.NEXT_STEP)) {
            return BaseResult.ofSuccess();
        }
        if (!Objects.equals(req.getRecipientType(), 2)) {
            return BaseResult.ofSuccess();
        }
        return recipientSupportService.hasValidCustomRecipients(req.getCampaignRecipientReqs())
                ? BaseResult.ofSuccess()
                : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_REQUIRED);
    }

    /**
     * 校验内容编辑步骤
     */
    private BaseResult<Void> validateContentEditReq(Long campaignId, EdmUmailCampaignContentEditReq req,
                                                    Integer abEnabled, boolean draft) {
        BaseResult<Void> templateIdValidateResult = validateTemplateRecordIds(campaignId, req);
        if (!templateIdValidateResult.isSuccess()) {
            return templateIdValidateResult;
        }
        return validateTemplateReqs(
                req == null ? Collections.emptyList() : req.getTemplates(),
                abEnabled,
                draft);
    }

    /**
     * 校验活动模板ID是否属于当前活动
     */
    private BaseResult<Void> validateTemplateRecordIds(Long campaignId, EdmUmailCampaignContentEditReq req) {
        List<EdmUmailCampaignTemplateReq> templates = req == null ? Collections.emptyList() : req.getTemplates();
        if (CollUtil.isEmpty(templates)) {
            return BaseResult.ofSuccess();
        }
        Set<Long> requestTemplateIds = new HashSet<>();
        List<Long> existTemplateIds = campaignTemplateMapper.selectList(
                        new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                                .select(EdmUmailCampaignTemplate::getId)
                                .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId))
                .stream()
                .map(EdmUmailCampaignTemplate::getId)
                .toList();
        Set<Long> existTemplateIdSet = new HashSet<>(existTemplateIds);
        for (EdmUmailCampaignTemplateReq template : templates) {
            if (template == null || template.getId() == null) {
                continue;
            }
            if (!requestTemplateIds.add(template.getId()) || !existTemplateIdSet.contains(template.getId())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_RECORD_INVALID);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验模板与变量配置
     */
    private BaseResult<Void> validateTemplateReqs(List<EdmUmailCampaignTemplateReq> templates,
                                                  Integer abEnabled, boolean draft) {
        if (CollUtil.isEmpty(templates)) {
            return draft ? BaseResult.ofSuccess() : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
        }

        boolean abEnabledFlag = EdmUmailYesNoEnum.isYes(abEnabled);
        int ratioTotal = 0;
        for (EdmUmailCampaignTemplateReq template : templates) {
            if (template == null) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
            }
            // 校验发件人昵称
            if (!draft && StrUtil.isBlank(template.getSenderName())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SENDER_NAME_EMPTY);
            }
            // 校验回复地址
            if (StrUtil.isBlank(template.getReplyAddress())) {
                if (!draft) {
                    return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_REPLY_ADDRESS_INVALID);
                }
            } else if (!Validator.isEmail(template.getReplyAddress())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_REPLY_ADDRESS_INVALID);
            }
            if (StrUtil.isBlank(template.getSubject())) {
                if (!draft) {
                    return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_SUBJECT_EMPTY);
                }
            } else if (template.getSubject().length() > 100) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_SUBJECT_LENGTH_INVALID);
            }
            if (!draft && StrUtil.isBlank(template.getContent())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_CONTENT_EMPTY);
            }
            BaseResult<Void> variableResult = validateVariableReqs(template.getVariables());
            if (!variableResult.isSuccess()) {
                return variableResult;
            }
            if (abEnabledFlag) {
                Integer abSendRatio = template.getAbSendRatio();
                if (!draft && (abSendRatio == null || abSendRatio <= 0)) {
                    return BaseResult.ofFail(EdmUmailErrorCode.AB_TEST_RATIO_INVALID);
                }
                if (abSendRatio != null && abSendRatio > 0) {
                    ratioTotal += abSendRatio;
                }
            }
        }

        if (!draft) {
            if (!abEnabledFlag && templates.size() != 1) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_COUNT_INVALID);
            }
            if (abEnabledFlag) {
                if (templates.size() < 2 || templates.size() > 3) {
                    return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_COUNT_INVALID);
                }
                if (ratioTotal != 100) {
                    return BaseResult.ofFail(EdmUmailErrorCode.AB_TEST_RATIO_INVALID);
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验模板变量配置
     */
    private BaseResult<Void> validateVariableReqs(List<EdmUmailCampaignVariableReq> variables) {
        if (CollUtil.isEmpty(variables)) {
            return BaseResult.ofSuccess();
        }
        for (EdmUmailCampaignVariableReq variable : variables) {
            // 变量允许为空，跳过null条目
            if (variable == null) {
                continue;
            }
            String variableCode = StrUtil.trim(variable.getCode());
            if (StrUtil.isBlank(variableCode)) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_VARIABLE_CONFIG_INVALID);
            }
            if (!Objects.equals(variable.getType(), 0) && !Objects.equals(variable.getType(), 1)) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_VARIABLE_CONFIG_INVALID);
            }
            String variableName = EdmUmailTemplateVariableSupport.normalizeVariableName(variable.getName());
            if (StrUtil.isBlank(variableName) && EdmUmailTemplateVariableEnum.getByCode(variableCode) == null) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_VARIABLE_CONFIG_INVALID);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 基本信息字段回填到活动主表
     */
    private void fillCampaignBasicInfo(EdmUmailCampaign campaign, EdmUmailCampaignBasicInfoReq req) {
        campaign.setName(req.getName());
        campaign.setAbEnabled(EdmUmailYesNoEnum.normalize(req.getAbEnabled()));
        campaign.setFilter(req.getFilter());
        campaign.setRecipientType(req.getRecipientType());
        campaign.setPlanCount(req.getCampaignRecipientReqs().size());
    }

    /**
     * 校验基本信息是否已保存
     */
    private BaseResult<EdmUmailCampaign> validateBasicInfoSaved(Long reqCampaignId,
                                                                EdmUmailCampaign campaign,
                                                                boolean forSend) {
        Long campaignId = campaign != null ? campaign.getId() : reqCampaignId;
        if (campaignId == null) {
            return BaseResult.ofFail(forSend
                    ? EdmUmailErrorCode.CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_SEND
                    : EdmUmailErrorCode.CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_CONTENT);
        }
        EdmUmailCampaign existCampaign = baseMapper.selectById(campaignId);
        if (existCampaign == null || existCampaign.getDeleteFlag() == NormalDeleteEnum.DELETED.getKey()) {
            return BaseResult.ofFail(forSend
                    ? EdmUmailErrorCode.CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_SEND
                    : EdmUmailErrorCode.CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_CONTENT);
        }
        return BaseResult.ofSuccess(existCampaign);
    }

    /**
     * 校验内容编辑是否已保存
     */
    private BaseResult<Void> validateContentEditSaved(Long campaignId) {
        if (campaignId == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_CONTENT_EDIT_NOT_SAVED_FOR_SEND);
        }
        Long templateCount = campaignTemplateMapper.selectCount(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId));
        if (templateCount == null || templateCount <= 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_CONTENT_EDIT_NOT_SAVED_FOR_SEND);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 比较暂停态请求中的变量配置是否完全一致
     */
    private boolean isSameTemplateVariables(List<EdmUmailCampaignVariableReq> reqVariables,
                                            List<EdmUmailCampaignVariableConfig> currentVariables) {
        if (CollUtil.isEmpty(reqVariables) && CollUtil.isEmpty(currentVariables)) {
            return true;
        }
        if (CollUtil.size(reqVariables) != CollUtil.size(currentVariables)) {
            return false;
        }
        List<String> reqSigns = reqVariables.stream()
                .filter(Objects::nonNull)
                .map(variable -> StrUtil.join("|",
                        StrUtil.trim(variable.getName()),
                        StrUtil.trim(variable.getCode()),
                        variable.getType()))
                .sorted()
                .toList();
        List<String> currentSigns = currentVariables.stream()
                .filter(Objects::nonNull)
                .map(variable -> StrUtil.join("|",
                        StrUtil.trim(variable.getName()),
                        StrUtil.trim(variable.getCode()),
                        variable.getType()))
                .sorted()
                .toList();
        return Objects.equals(reqSigns, currentSigns);
    }

    /**
     * 更新活动更新时间
     */
    private void touchCampaign(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return;
        }
        campaign.setUpdateBy(SecurityUtil.getUser().getUserId());
        campaign.setUpdateTime(new Date());
        baseMapper.updateById(campaign);
    }

    /**
     * 是否按草稿模式保存
     */
    private boolean isDraftSave(EdmUmailCampaignSaveReq req) {
        return !Objects.equals(req.getDraft(), 0);
    }

    /**
     * 是否需要在本次保存后自动发送
     */
    private boolean shouldAutoSend(EdmUmailCampaignSaveReq req) {
        if (req == null || req.getSendSetting() == null) {
            return false;
        }
        return Objects.equals(req.getOperationType(), EdmUmailCampaignOperationTypeEnum.SEND.getKey());
    }

    /**
     * 保存链路只有真正进入发送动作时才严格校验发送设置
     */
    private boolean shouldStrictValidateSendSettingOnSave(EdmUmailCampaignSaveReq req) {
        return shouldAutoSend(req);
    }

    /**
     * 保存链路只有明确发送动作才校验营销点数
     */
    private boolean shouldCheckBalanceOnSave(EdmUmailCampaignSaveReq req) {
        return shouldAutoSend(req);
    }

    /**
     * 是否为暂停态活动
     */
    private boolean isPausedCampaign(EdmUmailCampaign campaign) {
        return campaign != null && Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey());
    }

    /**
     * 发送前基于数据库最终状态做完整校验
     */
    private BaseResult<Void> validateCampaignReadyForSend(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> nameValidateResult = validateCampaignName(campaign.getName());
        if (!nameValidateResult.isSuccess()) {
            return nameValidateResult;
        }
        List<EdmUmailCampaignGroupMember> snapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaign.getId()));
        BaseResult<Void> targetValidateResult = recipientSupportService.validateSnapshotTargetSelection(snapshots);
        if (!targetValidateResult.isSuccess()) {
            return targetValidateResult;
        }
        EdmUmailCampaignSendSettingReq sendSettingReq = sendSettingSupportService.buildPersistedSendSettingReq(campaign);
        BaseResult<Void> sendAccountValidateResult = sendSettingSupportService.validateSendAccountConfig(
                sendSettingReq, false);
        if (!sendAccountValidateResult.isSuccess()) {
            return sendAccountValidateResult;
        }
        BaseResult<Void> sendSettingValidateResult = sendSettingSupportService.validateSendSettingConfig(
                sendSettingReq, campaign.getAbEnabled(), false);
        if (!sendSettingValidateResult.isSuccess()) {
            return sendSettingValidateResult;
        }
        BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = dispatchSupportService.buildSendTaskParam(sendSettingReq);
        if (!sendTaskParamResult.isSuccess()) {
            return BaseResult.ofFail(sendTaskParamResult.errorCode());
        }
        return validateTemplateReqs(buildPersistedTemplateReqs(campaign.getId()), campaign.getAbEnabled(), false);
    }

    /**
     * 基于数据库当前模板组装校验对象
     */
    private List<EdmUmailCampaignTemplateReq> buildPersistedTemplateReqs(Long campaignId) {
        List<EdmUmailCampaignTemplate> templates = campaignDetailSupportService.listCampaignTemplates(campaignId);
        if (CollUtil.isEmpty(templates)) {
            return Collections.emptyList();
        }
        List<Long> templateIds = templates.stream()
                .map(EdmUmailCampaignTemplate::getId)
                .collect(Collectors.toList());
        Map<Long, List<EdmUmailCampaignVariableConfig>> variableMap = variableConfigMapper.selectList(
                        new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                                .in(EdmUmailCampaignVariableConfig::getTemplateId, templateIds))
                .stream()
                .collect(Collectors.groupingBy(EdmUmailCampaignVariableConfig::getTemplateId));
        List<EdmUmailCampaignTemplateReq> templateReqs = new ArrayList<>();
        for (EdmUmailCampaignTemplate template : templates) {
            EdmUmailCampaignTemplateReq templateReq = new EdmUmailCampaignTemplateReq();
            templateReq.setId(template.getId());
            templateReq.setTemplateId(template.getTemplateId());
            templateReq.setName(template.getName());
            templateReq.setSubject(template.getSubject());
            templateReq.setSenderName(template.getSenderName());
            templateReq.setReplyAddress(template.getReplyAddress());
            templateReq.setContent(template.getContent());
            templateReq.setAbSendRatio(template.getAbSendRatio());
            List<EdmUmailCampaignVariableReq> variableReqs = new ArrayList<>();
            for (EdmUmailCampaignVariableConfig variable : variableMap.getOrDefault(template.getId(), Collections.emptyList())) {
                EdmUmailCampaignVariableReq variableReq = new EdmUmailCampaignVariableReq();
                variableReq.setName(variable.getName());
                variableReq.setCode(variable.getCode());
                variableReq.setType(variable.getType());
                variableReqs.add(variableReq);
            }
            templateReq.setVariables(variableReqs);
            templateReqs.add(templateReq);
        }
        return templateReqs;
    }

    /**
     * 保存成功后根据请求决定是否触发发送
     */
    private BaseResult<EdmUmailCampaignDetailResp> buildCampaignSaveResult(EdmUmailCampaign campaign, EdmUmailCampaignSaveReq req) {
        if (campaign == null || campaign.getId() == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        EdmUmailCampaign latestCampaign = baseMapper.selectById(campaign.getId());
        if (latestCampaign != null) {
            campaign = latestCampaign;
        }
        campaignDetailSupportService.fillEstimatedCost(campaign);
        EdmUmailCampaignDetailResp detailResp = buildCampaignDetailResp(campaign);
        // 第三步仅保存时不触发营销点数校验，只有 operationType=3 才进入发送链路
        if (!shouldCheckBalanceOnSave(req)) {
            return BaseResult.ofSuccess(detailResp);
        }

        BaseResult<Void> readyValidateResult = validateCampaignReadyForSend(campaign);
        if (!readyValidateResult.isSuccess()) {
            return copyFailOrThrow(readyValidateResult, true);
        }
        BaseResult<Void> sendResult = triggerSendAfterSave(campaign);
        latestCampaign = baseMapper.selectById(campaign.getId());
        if (latestCampaign != null) {
            campaign = latestCampaign;
            campaignDetailSupportService.fillEstimatedCost(campaign);
            detailResp = buildCampaignDetailResp(campaign);
        }
        if (!sendResult.isSuccess()) {
            return copyFailResult(sendResult, detailResp);
        }
        return BaseResult.ofSuccess(detailResp);
    }

    /**
     * 保存后的发送动作按活动当前状态分流：
     * 草稿态走启动，暂停态走恢复，其他状态不允许继续发送
     */
    private BaseResult<Void> triggerSendAfterSave(EdmUmailCampaign campaign) {
        if (campaign == null || campaign.getId() == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.DRAFT.getKey())) {
            return start(campaign.getId());
        }
        if (Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey())) {
            return resumeCampaign(campaign.getId());
        }
        return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_STATUS_NOT_ALLOW);
    }

    /**
     * 当前保存链路若已发生写库，失败时需抛出异常触发事务回滚
     */
    private <T> BaseResult<T> copyFailOrThrow(BaseResult<?> source, boolean rollbackRequired) {
        if (rollbackRequired) {
            throw new ServiceException(source.errorCode(), source.getArgs());
        }
        return copyFailResult(source);
    }

    /**
     * 保留动态错误文案与国际化参数，避免同步失败时被静态错误码文案覆盖
     */
    private <T> BaseResult<T> copyFailResult(BaseResult<?> source) {
        return copyFailResult(source, null);
    }

    /**
     * 保留动态错误文案与国际化参数，避免同步失败时被静态错误码文案覆盖
     */
    private <T> BaseResult<T> copyFailResult(BaseResult<?> source, T data) {
        BaseResult<T> result = BaseResult.ofFail(source.getCode(), source.getMsg(), data);
        if (StrUtil.isNotBlank(source.getI18nKey())) {
            result.setI18nKey(source.getI18nKey());
        }
        if (source.getArgs() != null) {
            result.setArgs(source.getArgs());
        }
        return result;
    }

    /**
     * 校验当前活动是否在当前用户的可查看范围内
     */
    private BaseResult<Void> validateCampaignViewPermission(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        int authCount = baseMapper.detailPermissionCheck(campaign.getId(), campaign.getOrgId(), new PermissionParamVo());
        if (authCount <= 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCESS_NO_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验当前活动是否在当前用户的可操作范围内
     */
    private BaseResult<Void> validateCampaignOperatePermission(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Set<Long> permittedCreatorIds = buildCampaignPermittedCreatorIds(user, campaign.getOrgId());
        if (!permittedCreatorIds.contains(campaign.getCreateBy())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCESS_NO_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取当前用户可操作的活动创建人范围（自己 + 下属）
     */
    private Set<Long> buildCampaignPermittedCreatorIds(SimpleUserInfo user, Long orgId) {
        Set<Long> permittedCreatorIds = new HashSet<>();
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), orgId);
        if (CollUtil.isNotEmpty(subUserIds)) {
            permittedCreatorIds.addAll(subUserIds);
        }
        permittedCreatorIds.add(user.getUserId());
        return permittedCreatorIds;
    }

    /**
     * 查询创建人名称
     */
    private String resolveCreateByName(EdmUmailCampaign campaign) {
        if (campaign == null || campaign.getCreateBy() == null) {
            return null;
        }
        Map<Long, String> userMap = sysUserQueryService.getUserIdNameMapByUserIds(
                Collections.singletonList(campaign.getCreateBy()));
        return userMap.get(campaign.getCreateBy());
    }

    /**
     * 组装活动详情返回，供详情查询和保存成功后复用
     */
    private EdmUmailCampaignDetailResp buildCampaignDetailResp(EdmUmailCampaign campaign) {
        EdmUmailCampaignDetailResp resp = new EdmUmailCampaignDetailResp();
        if (campaign == null) {
            return resp;
        }
        BeanUtils.copyProperties(campaign, resp);
        resp.setCreateByName(resolveCreateByName(campaign));
        List<EdmUmailCampaignTemplate> templates = campaignDetailSupportService.listCampaignTemplates(campaign.getId());
        resp.setTemplates(templates);
        if (!Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.FINISHED.getKey())) {
            // 未完成仅返回编辑/发送页所需数据
            campaignDetailSupportService.fillUnfinishedDetail(campaign, templates, resp);
        }
        return resp;
    }

    /**
     * 查询模板邮件详情（查看页面点击邮件主题弹窗）
     */
    public BaseResult<EdmUmailCampaignTemplateDetailResp> getTemplateDetail(Long campaignId, Long templateId) {
        // 查询活动
        EdmUmailCampaign campaign = baseMapper.selectById(campaignId);
        if (Objects.isNull(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignViewPermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        return campaignDetailSupportService.getTemplateDetail(campaignId, templateId);
    }

    private List<EdmUmailCampaignRecipientReq> loadCustomRecipients(EdmUmailCampaignBasicInfoReq req,
                                                                    SecurityUserInfo user,
                                                                    EdmUmailCampaignOperationTypeEnum operationType,
                                                                    Long campaignId) {
        if (req == null) {
            return Collections.emptyList();
        }
        // 根据收件人类型：1客群 2自定义，获取数据
        Integer recipientType = req.getRecipientType();
        if (Objects.isNull(recipientType)) {
            return Collections.emptyList();
        }
        if (Objects.equals(recipientType, 1)) {
            return loadGroupRecipients(req, user, operationType);
        }
        if (Objects.equals(recipientType, 2)) {
            if (!recipientSupportService.hasConfiguredCustomRecipients(req.getCustomRecipients())) {
                return Collections.emptyList();
            }
            edmUmailCustomerGroupService.validateCampaignRecipientLimit(req.getCustomRecipients(), user, 150000);

            boolean isUpdate = campaignId != null;
            List<EdmUmailCustomerGroupMember> memberList =
                    edmUmailCustomerGroupService.getGroupMemberListByGroupId(req.getCustomRecipients(), user, isUpdate);

            if (CollUtil.isNotEmpty(memberList)) {
                Map<String, EdmUmailCustomerGroupMember> groupMemberMap = edmUmailCustomerGroupService.repeatEdmUmailCustomerGroupMemberMap(memberList);
                memberList = new ArrayList<>(groupMemberMap.values());
            }

            List<EdmUmailCampaignRecipientReq> recipientList = convertEdmUmailCustomerGroupMemberList(memberList);
            if (isUpdate) {
                recipientList = recipientSupportService.filterNewRecipientsByOldData(campaignId, req.getCustomRecipients(), recipientList);
            }
            return recipientList;
        }
        return Collections.emptyList();
    }

    /**
     * 加载客群收件人
     */
    private List<EdmUmailCampaignRecipientReq> loadGroupRecipients(EdmUmailCampaignBasicInfoReq req,
                                                                   SecurityUserInfo user,
                                                                   EdmUmailCampaignOperationTypeEnum operationType) {
        List<Long> groupIds = req.getGroupIds();
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyList();
        }
        // 查询客群
        List<EdmUmailCustomerGroup> groups = edmUmailCustomerGroupService.getGroupListByGroupIds(groupIds);
        if (CollUtil.isEmpty(groups)) {
            if (Objects.equals(operationType, EdmUmailCampaignOperationTypeEnum.NEXT_STEP)) {
                throw new ServiceException(EdmUmailErrorCode.CAMPAIGN_GROUP_EMPTY);
            }
            return Collections.emptyList();
        }
        Map<Boolean, List<EdmUmailCustomerGroup>> groupByTypeMap = groups.stream()
                .collect(Collectors.partitioningBy(g -> g.getType().equals(EdmUmailCustomerGroupTypeEnum.STATIC.getKey())));
        List<EdmUmailCustomerGroupMember> groupMembers = new ArrayList<>();
        // 获取静态客群数据
        List<EdmUmailCustomerGroup> staticGroups = groupByTypeMap.get(true);
        if (CollUtil.isNotEmpty(staticGroups)) {
            List<Long> staticGroupIds = staticGroups.stream().map(EdmUmailCustomerGroup::getId).collect(Collectors.toList());
            List<EdmUmailCustomerGroupMember> staticMemberList = edmUmailCustomerGroupService.getStaticMemberListByGroupIds(staticGroupIds);
            groupMembers.addAll(staticMemberList);
        }
        // 获取动态客群数据
        List<EdmUmailCustomerGroup> dynamicGroups = groupByTypeMap.get(false);
        if (CollUtil.isNotEmpty(dynamicGroups)) {
            List<EdmUmailCustomerGroupMember> dynamicMemberList = edmUmailCustomerGroupService.getDynamicGroupMemberListByGroupIds(dynamicGroups, user);
            groupMembers.addAll(dynamicMemberList);
        }
        List<EdmUmailCustomerGroupMember> memberList = new ArrayList<>();
        if (CollUtil.isNotEmpty(groupMembers)) {
            Map<String, EdmUmailCustomerGroupMember> groupMemberMap = edmUmailCustomerGroupService.repeatEdmUmailCustomerGroupMemberMap(groupMembers);
            memberList = new ArrayList<>(groupMemberMap.values());
        }
        return convertEdmUmailCustomerGroupMemberList(memberList);
    }

    private List<EdmUmailCampaignRecipientReq> convertEdmUmailCustomerGroupMemberList(List<EdmUmailCustomerGroupMember> memberList) {
        List<EdmUmailCampaignRecipientReq> recipientList = new ArrayList<>();
        if (CollUtil.isEmpty(memberList)) {
            return recipientList;
        }
        for (EdmUmailCustomerGroupMember edmUmailCustomerGroupMember : memberList) {
            EdmUmailCampaignRecipientReq recipient = new EdmUmailCampaignRecipientReq();
            recipient.setGroupId(edmUmailCustomerGroupMember.getGroupId());
            recipient.setDataId(edmUmailCustomerGroupMember.getDataId());
            recipient.setDataName(edmUmailCustomerGroupMember.getDataName());
            recipient.setSource(edmUmailCustomerGroupMember.getSource());
            recipient.setMail(edmUmailCustomerGroupMember.getMail());
            recipient.setMailType(edmUmailCustomerGroupMember.getMailType());
            recipient.setName(edmUmailCustomerGroupMember.getName());
            recipient.setSex(edmUmailCustomerGroupMember.getSex());
            recipient.setDuty(edmUmailCustomerGroupMember.getDuty());
            recipient.setCountry(edmUmailCustomerGroupMember.getCountry());
            recipient.setDataStatus(edmUmailCustomerGroupMember.getDataStatus());
            recipientList.add(recipient);
        }
        return recipientList;
    }

    /**
     * 解析请求中的来源模板ID：
     * 1. 前端显式传值时直接使用
     * 2. 前端未传来源模板ID时，回落到活动模板记录ID，表示当前为自定义模板
     */
    private Long resolveTemplateSourceId(EdmUmailCampaignTemplateReq templateReq) {
        if (templateReq == null) {
            return null;
        }
        if (templateReq.getTemplateId() != null) {
            return templateReq.getTemplateId();
        }
        return templateReq.getId();
    }

    public BaseResult<EdmUmailCampaignTemplateResp> getCampaignTemplateDetail(Long campaignId, Long templateId) {
        // 查询活动
        EdmUmailCampaign campaign = baseMapper.selectById(campaignId);
        if (Objects.isNull(campaign)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        BaseResult<Void> accessResult = validateCampaignViewPermission(campaign);
        if (!accessResult.isSuccess()) {
            return BaseResult.ofFail(accessResult.errorCode());
        }
        return campaignDetailSupportService.getCampaignTemplateDetail(campaignId, templateId);
    }
}
