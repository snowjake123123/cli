package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import com.huake.erp.bo.enums.BoClueStageEnum;
import com.huake.erp.bo.enums.BoClueTraceStatusEnum;
import com.huake.erp.bo.enums.BoClueTypeEnum;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.edm.clue.service.BoClueBaseService;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationImportRecordMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationReceiveLeadMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSourceMapper;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationImportMessageDto;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationImportRecord;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationReceiveLead;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationAssignTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationBusinessTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportResultStatusEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportTargetEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 线索聚合导入处理服务
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Slf4j
@Service
public class MarketingLeadAggregationImportProcessService {

    private static final String PARSE_FAILED_REASON = "平台字段解析失败";
    private static final String PLATFORM_LEAD_ID_EMPTY_REASON = "平台线索ID为空";
    private static final String CONTACT_INFO_EMPTY_REASON =
            "缺少有效联系方式（手机号、邮箱、微信、QQ、WhatsApp均为空）";
    private static final String RECEIVE_DATA_NOT_EXIST_REASON = "接收原始数据不存在";
    private static final String IMPORT_RECORD_NOT_EXIST_REASON = "导入记录不存在";
    private static final String SOURCE_NOT_EXIST_REASON = "来源配置不存在";
    private static final String MESSAGE_CONTEXT_MISSING_REASON = "导入消息缺少租户或组织上下文";
    private static final String IMPORT_TARGET_INVALID_REASON = "导入目标配置无效";
    private static final String PRIVATE_CUSTOMER_OWNER_INVALID_REASON = "私海客户分配人失效";
    private static final String PUBLIC_CUSTOMER_DEPT_INVALID_REASON = "公海客户部门配置无效";
    private static final String PRIVATE_CLUE_ASSIGN_FAILED_REASON = "私海线索分配失败，已兜底导入公海线索";
    private static final String CLUE_DUPLICATE_REASON = "线索系统判重命中";
    private static final String CUSTOMER_DUPLICATE_REASON = "客户系统判重命中";
    private static final String CLUE_SAVE_FAILED_REASON = "线索写入失败";
    private static final String CUSTOMER_SAVE_FAILED_REASON = "客户写入失败";
    private static final String CUSTOMER_ASSIGN_FAILED_REASON = "私海客户分配失败，已兜底导入公海客户";
    private static final String CUSTOMER_CREATE_OPERATION_REASON_TEMPLATE = "线索聚合导入创建，来源：%s，平台：%s，导入记录ID：%s";

    @Resource
    private MarketingLeadAggregationReceiveLeadMapper receiveLeadMapper;

    @Resource
    private MarketingLeadAggregationImportRecordMapper importRecordMapper;

    @Resource
    private MarketingLeadAggregationSourceMapper sourceMapper;

    @Resource
    private MarketingLeadAggregationParserService parserService;

    @Resource
    private MarketingLeadAggregationImportRecordService importRecordService;

    @Resource
    private BoClueBaseService boClueBaseService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysDeptService sysDeptService;

    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private MarketingLeadAggregationAssignCountService assignCountService;

    @Resource
    private MarketingLeadAggregationGeoNormalizeService geoNormalizeService;

    @Transactional(rollbackFor = Exception.class)
    public void importReceiveLead(MarketingLeadAggregationImportMessageDto messageDto, int deliveryAttempt) {
        if (Objects.isNull(messageDto) || !JHLongUtil.isNotNullOrZero(messageDto.getReceiveId())) {
            log.warn("线索聚合导入消息为空, messageDto={}", messageDto);
            return;
        }
        withMessageSystemContext(messageDto, () -> doImportReceiveLead(messageDto, deliveryAttempt));
    }

    @Transactional(rollbackFor = Exception.class)
    public void markFailedAfterRetry(MarketingLeadAggregationImportMessageDto messageDto, int deliveryAttempt, String failReason) {
        if (Objects.isNull(messageDto) || !JHLongUtil.isNotNullOrZero(messageDto.getReceiveId())) {
            log.warn("线索聚合重试失败消息为空, messageDto={}, failReason={}", messageDto, failReason);
            return;
        }
        withMessageSystemContext(messageDto, () -> markFailedByReceiveId(messageDto.getReceiveId(), deliveryAttempt, failReason));
    }

    private void doImportReceiveLead(MarketingLeadAggregationImportMessageDto messageDto, int deliveryAttempt) {
        MarketingLeadAggregationReceiveLead receiveLead = receiveLeadMapper.selectById(messageDto.getReceiveId());
        if (Objects.isNull(receiveLead)) {
            markFailedByReceiveId(messageDto.getReceiveId(), deliveryAttempt, RECEIVE_DATA_NOT_EXIST_REASON);
            return;
        }
        MarketingLeadAggregationImportRecord importRecord = getImportRecord(receiveLead.getReceiveId());
        if (Objects.isNull(importRecord)) {
            markSourceResult(receiveLead.getSourceId(), MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    null, IMPORT_RECORD_NOT_EXIST_REASON);
            return;
        }
        MarketingLeadAggregationSource source = getSource(receiveLead.getSourceId());
        if (Objects.isNull(source)) {
            updateImportRecord(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    SOURCE_NOT_EXIST_REASON, deliveryAttempt, null, null, null, null);
            markSourceResult(receiveLead.getSourceId(), MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    null, SOURCE_NOT_EXIST_REASON);
            return;
        }

        MarketingLeadAggregationStandardLeadDto standardLead = parserService.parse(
                source.getSourcePlatform(), receiveLead.getSourceId(), receiveLead.getRawPayload());
        fillParsedFields(importRecord, standardLead);
        importRecordService.saveParsedFields(importRecord);
        String invalidReason = resolveInvalidStandardLeadReason(standardLead);
        if (StrUtil.isNotBlank(invalidReason)) {
            updateImportRecord(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    invalidReason, deliveryAttempt, null, null, null, null);
            markSourceResult(receiveLead.getSourceId(), MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    null, invalidReason);
            return;
        }

        SecurityUserInfo operateUser = buildOperateUser(messageDto, source);
        // 异步任务仍以系统身份执行，但公共创建字段取来源配置的创建人。
        HuakeSecurityContextHolder.setContext(operateUser);
        processByTarget(importRecord, source, standardLead, operateUser, deliveryAttempt);
    }

    private void withMessageSystemContext(MarketingLeadAggregationImportMessageDto messageDto, Runnable task) {
        if (Objects.isNull(messageDto) || !hasMessageContext(messageDto)) {
            log.error("线索聚合导入消息上下文缺失, reason={}, messageDto={}", MESSAGE_CONTEXT_MISSING_REASON, messageDto);
            return;
        }
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(buildSystemOperateUser(messageDto));
        try {
            task.run();
        } finally {
            restoreSecurityContext(previousUser);
        }
    }

    private boolean hasMessageContext(MarketingLeadAggregationImportMessageDto messageDto) {
        return JHLongUtil.isNotNullOrZero(messageDto.getTenantId())
                && JHLongUtil.isNotNullOrZero(messageDto.getOrgId());
    }

    private void processByTarget(MarketingLeadAggregationImportRecord importRecord,
                                 MarketingLeadAggregationSource source,
                                 MarketingLeadAggregationStandardLeadDto standardLead,
                                 SecurityUserInfo operateUser,
                                 int deliveryAttempt) {
        MarketingLeadAggregationGeoNormalizeResult geoResult = geoNormalizeService.normalize(standardLead);
        MarketingLeadAggregationImportTargetEnum importTargetEnum =
                MarketingLeadAggregationImportTargetEnum.getByCode(source.getImportTarget());
        if (Objects.isNull(importTargetEnum)) {
            updateImportRecord(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    IMPORT_TARGET_INVALID_REASON, deliveryAttempt, null, null, null, null);
            markSourceResult(source.getSourceId(), MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    null, IMPORT_TARGET_INVALID_REASON);
            return;
        }
        if (MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(importTargetEnum)
                || MarketingLeadAggregationImportTargetEnum.PUBLIC_CLUE.equals(importTargetEnum)) {
            handleClueImport(importRecord, source, standardLead, geoResult, operateUser, importTargetEnum, deliveryAttempt);
            return;
        }
        handleCustomerImport(importRecord, source, standardLead, geoResult, operateUser, importTargetEnum, deliveryAttempt);
    }

    private void handleClueImport(MarketingLeadAggregationImportRecord importRecord,
                                  MarketingLeadAggregationSource source,
                                  MarketingLeadAggregationStandardLeadDto standardLead,
                                  MarketingLeadAggregationGeoNormalizeResult geoResult,
                                  SecurityUserInfo operateUser,
                                  MarketingLeadAggregationImportTargetEnum importTargetEnum,
                                  int deliveryAttempt) {
        boolean privateClue = MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(importTargetEnum);
        List<SysUser> assignUsers = privateClue ? resolveAssignUsers(source) : Collections.emptyList();
        MarketingLeadAggregationImportTargetEnum finalTargetEnum = privateClue && CollUtil.isEmpty(assignUsers)
                ? MarketingLeadAggregationImportTargetEnum.PUBLIC_CLUE : importTargetEnum;

        BoClueBaseDto clueDto = buildClueDto(standardLead, geoResult, source, finalTargetEnum, null);
        List<String> duplicateFields = boClueBaseService.checkDuplicate(clueDto);
        if (CollUtil.isNotEmpty(duplicateFields)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.DUPLICATE.getCode(),
                    buildDuplicateReason(CLUE_DUPLICATE_REASON, duplicateFields), deliveryAttempt,
                    null, null, null, null, false);
            return;
        }

        SysUser selectedAssignUser = null;
        if (MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(finalTargetEnum)) {
            selectedAssignUser = selectAssignUser(source, assignUsers, operateUser);
            clueDto = buildClueDto(standardLead, geoResult, source, finalTargetEnum, selectedAssignUser);
        }

        BaseResult<BoClueBase> saveResult = boClueBaseService.saveAggregationLead(clueDto, operateUser);
        if (!saveResult.isSuccess() || Objects.isNull(saveResult.getData())) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    firstNonBlank(saveResult.getMsg(), CLUE_SAVE_FAILED_REASON), deliveryAttempt, null, null,
                    resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), false);
            return;
        }

        BoClueBase clueBase = saveResult.getData();
        boolean fallbackPublicClue = privateClue && MarketingLeadAggregationImportTargetEnum.PUBLIC_CLUE.equals(finalTargetEnum);
        markProcessed(importRecord, fallbackPublicClue
                        ? MarketingLeadAggregationImportResultStatusEnum.ASSIGN_FAILED.getCode()
                        : MarketingLeadAggregationImportResultStatusEnum.SUCCESS.getCode(),
                fallbackPublicClue ? PRIVATE_CLUE_ASSIGN_FAILED_REASON : null,
                deliveryAttempt, clueBase.getClueId(), clueBase.getClueCode(),
                resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), true);
    }

    private void handleCustomerImport(MarketingLeadAggregationImportRecord importRecord,
                                      MarketingLeadAggregationSource source,
                                      MarketingLeadAggregationStandardLeadDto standardLead,
                                      MarketingLeadAggregationGeoNormalizeResult geoResult,
                                      SecurityUserInfo operateUser,
                                      MarketingLeadAggregationImportTargetEnum importTargetEnum,
                                      int deliveryAttempt) {
        boolean privateCustomer = MarketingLeadAggregationImportTargetEnum.PRIVATE_CUSTOMER.equals(importTargetEnum);
        CrmCustomerUpsertVo duplicateCheckVo = buildCustomerDuplicateCheckVo(standardLead, geoResult, source);
        BaseResult<Object> duplicateResult = crmCustomerBaseService.checkAggregationCustomerDuplicate(duplicateCheckVo, operateUser);
        if (!duplicateResult.isSuccess()) {
            markCustomerCheckFailed(importRecord, duplicateResult, deliveryAttempt);
            return;
        }

        List<SysDept> publicDepts = resolvePublicDepts(source);
        if (!privateCustomer && CollUtil.isEmpty(publicDepts)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    PUBLIC_CUSTOMER_DEPT_INVALID_REASON, deliveryAttempt, null, null, null, null, false);
            return;
        }

        List<SysUser> assignUsers = privateCustomer ? resolveAssignUsers(source) : Collections.emptyList();
        if (privateCustomer && CollUtil.isEmpty(assignUsers)) {
            if (CollUtil.isEmpty(publicDepts)) {
                markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                        PUBLIC_CUSTOMER_DEPT_INVALID_REASON, deliveryAttempt, null, null, null, null, false);
                return;
            }
            SysDept selectedDept = selectPublicDept(source, publicDepts, operateUser);
            saveAsPublicCustomer(importRecord, source, standardLead, geoResult, operateUser, selectedDept,
                    deliveryAttempt, PRIVATE_CUSTOMER_OWNER_INVALID_REASON);
            return;
        }

        if (!privateCustomer) {
            SysDept selectedDept = selectPublicDept(source, publicDepts, operateUser);
            savePublicCustomer(importRecord, source, standardLead, geoResult, operateUser, selectedDept, deliveryAttempt);
            return;
        }

        SysUser selectedAssignUser = selectAssignUser(source, assignUsers, operateUser);
        CrmCustomerUpsertVo upsertVo = buildCustomerUpsertVo(standardLead, geoResult, source, selectedAssignUser);
        String operationReason = buildCustomerCreateOperationReason(importRecord, source);
        BaseResult<CrmCustomerInsertRespVo> saveResult = crmCustomerBaseService.insertAggregationCustomer(
                upsertVo, operateUser, CustomerStatusEnum.NORMAL.getValue(), Collections.emptyList(),
                source.getSourceAuxId(), operationReason);
        if (saveResult.isSuccess() && Objects.nonNull(saveResult.getData())) {
            CrmCustomerInsertRespVo insertRespVo = saveResult.getData();
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.SUCCESS.getCode(),
                    null, deliveryAttempt, insertRespVo.getCustomerId(), insertRespVo.getCustomerCode(),
                    resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), true);
            return;
        }

        if (shouldFallbackToPublic(saveResult)) {
            if (CollUtil.isEmpty(publicDepts)) {
                markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                        PUBLIC_CUSTOMER_DEPT_INVALID_REASON, deliveryAttempt, null, null,
                        resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), false);
                return;
            }
            SysDept selectedDept = selectPublicDept(source, publicDepts, operateUser);
            saveAsPublicCustomer(importRecord, source, standardLead, geoResult, operateUser, selectedDept,
                    deliveryAttempt, firstNonBlank(saveResult.getMsg(), CUSTOMER_ASSIGN_FAILED_REASON));
            return;
        }

        if (isCustomerDuplicate(saveResult)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.DUPLICATE.getCode(),
                    firstNonBlank(saveResult.getMsg(), CUSTOMER_DUPLICATE_REASON), deliveryAttempt, null, null,
                    resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), false);
            return;
        }

        markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                firstNonBlank(saveResult.getMsg(), CUSTOMER_SAVE_FAILED_REASON), deliveryAttempt, null, null,
                resolveUserId(selectedAssignUser), resolveUserName(selectedAssignUser), false);
    }

    private void markCustomerCheckFailed(MarketingLeadAggregationImportRecord importRecord,
                                         BaseResult<?> checkResult,
                                         int deliveryAttempt) {
        markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.DUPLICATE.getCode(),
                firstNonBlank(checkResult.getMsg(), CUSTOMER_DUPLICATE_REASON),
                deliveryAttempt, null, null, null, null, false);
    }

    /**
     * 私海客户分配失败时兜底导入公海客户。
     */
    private void saveAsPublicCustomer(MarketingLeadAggregationImportRecord importRecord,
                                      MarketingLeadAggregationSource source,
                                      MarketingLeadAggregationStandardLeadDto standardLead,
                                      MarketingLeadAggregationGeoNormalizeResult geoResult,
                                      SecurityUserInfo operateUser,
                                       SysDept selectedDept,
                                       int deliveryAttempt,
                                       String failReason) {
        CrmCustomerUpsertVo publicUpsertVo = buildCustomerUpsertVo(standardLead, geoResult, source, null);
        String operationReason = buildCustomerCreateOperationReason(importRecord, source);
        BaseResult<CrmCustomerInsertRespVo> publicResult = crmCustomerBaseService.insertAggregationCustomer(
                publicUpsertVo, operateUser, CustomerStatusEnum.PUBLIC.getValue(),
                Collections.singletonList(selectedDept.getDeptId()), source.getSourceAuxId(), operationReason);
        if (publicResult.isSuccess() && Objects.nonNull(publicResult.getData())) {
            CrmCustomerInsertRespVo insertRespVo = publicResult.getData();
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.ASSIGN_FAILED.getCode(),
                    failReason, deliveryAttempt, insertRespVo.getCustomerId(), insertRespVo.getCustomerCode(),
                    selectedDept.getDeptId(), selectedDept.getDeptName(), true);
            return;
        }
        if (isCustomerDuplicate(publicResult)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.DUPLICATE.getCode(),
                    firstNonBlank(publicResult.getMsg(), CUSTOMER_DUPLICATE_REASON), deliveryAttempt, null, null,
                    selectedDept.getDeptId(), selectedDept.getDeptName(), false);
            return;
        }
        markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                firstNonBlank(publicResult.getMsg(), CUSTOMER_SAVE_FAILED_REASON), deliveryAttempt, null, null,
                selectedDept.getDeptId(), selectedDept.getDeptName(), false);
    }

    private void savePublicCustomer(MarketingLeadAggregationImportRecord importRecord,
                                    MarketingLeadAggregationSource source,
                                    MarketingLeadAggregationStandardLeadDto standardLead,
                                    MarketingLeadAggregationGeoNormalizeResult geoResult,
                                    SecurityUserInfo operateUser,
                                     SysDept selectedDept,
                                     int deliveryAttempt) {
        if (Objects.isNull(selectedDept)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                    PUBLIC_CUSTOMER_DEPT_INVALID_REASON, deliveryAttempt, null, null, null, null, false);
            return;
        }
        CrmCustomerUpsertVo publicUpsertVo = buildCustomerUpsertVo(standardLead, geoResult, source, null);
        String operationReason = buildCustomerCreateOperationReason(importRecord, source);
        BaseResult<CrmCustomerInsertRespVo> publicResult = crmCustomerBaseService.insertAggregationCustomer(
                publicUpsertVo, operateUser, CustomerStatusEnum.PUBLIC.getValue(),
                Collections.singletonList(selectedDept.getDeptId()), source.getSourceAuxId(), operationReason);
        if (publicResult.isSuccess() && Objects.nonNull(publicResult.getData())) {
            CrmCustomerInsertRespVo insertRespVo = publicResult.getData();
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.SUCCESS.getCode(),
                    null, deliveryAttempt, insertRespVo.getCustomerId(), insertRespVo.getCustomerCode(),
                    selectedDept.getDeptId(), selectedDept.getDeptName(), true);
            return;
        }
        if (isCustomerDuplicate(publicResult)) {
            markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.DUPLICATE.getCode(),
                    firstNonBlank(publicResult.getMsg(), CUSTOMER_DUPLICATE_REASON), deliveryAttempt, null, null,
                    selectedDept.getDeptId(), selectedDept.getDeptName(), false);
            return;
        }
        markProcessed(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                firstNonBlank(publicResult.getMsg(), CUSTOMER_SAVE_FAILED_REASON), deliveryAttempt, null, null,
                selectedDept.getDeptId(), selectedDept.getDeptName(), false);
    }

    private MarketingLeadAggregationImportRecord getImportRecord(Long receiveId) {
        return importRecordMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationImportRecord>()
                .eq(MarketingLeadAggregationImportRecord::getReceiveId, receiveId)
                .last("LIMIT 1"));
    }

    private MarketingLeadAggregationSource getSource(Long sourceId) {
        return sourceMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getSourceId, sourceId));
    }

    /**
     * 构建客户创建操作记录说明，便于前端时间轴追溯聚合来源。
     */
    private String buildCustomerCreateOperationReason(MarketingLeadAggregationImportRecord importRecord,
                                                      MarketingLeadAggregationSource source) {
        String sourceName = Objects.nonNull(source) && StrUtil.isNotBlank(source.getSourceName())
                ? source.getSourceName()
                : Objects.nonNull(importRecord) ? importRecord.getSourceNameSnapshot() : StrUtil.EMPTY;
        MarketingLeadAggregationSourcePlatformEnum platformEnum = Objects.nonNull(source)
                ? MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform())
                : Objects.nonNull(importRecord)
                ? MarketingLeadAggregationSourcePlatformEnum.getByCode(importRecord.getSourcePlatform())
                : null;
        String platformName = Objects.nonNull(platformEnum) ? platformEnum.getDesc() : StrUtil.EMPTY;
        Long recordId = Objects.nonNull(importRecord) ? importRecord.getRecordId() : null;
        return String.format(CUSTOMER_CREATE_OPERATION_REASON_TEMPLATE, sourceName, platformName, recordId);
    }

    private void fillParsedFields(MarketingLeadAggregationImportRecord importRecord,
                                  MarketingLeadAggregationStandardLeadDto standardLead) {
        if (Objects.isNull(importRecord) || Objects.isNull(standardLead)) {
            return;
        }
        importRecord.setLeadName(resolveImportRecordName(importRecord, standardLead));
        importRecord.setContactName(resolveContactName(standardLead));
        importRecord.setContactPhone(standardLead.getPhone());
        importRecord.setContactEmail(standardLead.getEmail());
    }

    private String resolveInvalidStandardLeadReason(MarketingLeadAggregationStandardLeadDto standardLead) {
        if (Objects.isNull(standardLead)) {
            return PARSE_FAILED_REASON;
        }
        if (StrUtil.isBlank(standardLead.getPlatformLeadId())) {
            return PLATFORM_LEAD_ID_EMPTY_REASON;
        }
        if (!hasAnyContactValue(standardLead)) {
            return CONTACT_INFO_EMPTY_REASON;
        }
        return null;
    }

    private boolean hasAnyContactValue(MarketingLeadAggregationStandardLeadDto standardLead) {
        return StrUtil.isNotBlank(standardLead.getPhone())
                || StrUtil.isNotBlank(standardLead.getEmail())
                || StrUtil.isNotBlank(standardLead.getWechat())
                || StrUtil.isNotBlank(standardLead.getQq())
                || StrUtil.isNotBlank(standardLead.getWhatsapp());
    }

    private SecurityUserInfo buildSystemOperateUser(MarketingLeadAggregationImportMessageDto messageDto) {
        SecurityUserInfo systemUser = SecurityUserInfo.build(
                messageDto.getTenantId(), messageDto.getOrgId(), CommonConstants.SYSTEM_BY);
        systemUser.setRealName(CommonConstants.SYSTEM_NAME);
        return systemUser;
    }

    /**
     * 构建线索聚合执行人，业务数据创建人取来源配置的创建人。
     *
     * @param messageDto 导入消息
     * @param source     来源配置
     * @return 聚合执行人
     */
    private SecurityUserInfo buildOperateUser(MarketingLeadAggregationImportMessageDto messageDto,
                                              MarketingLeadAggregationSource source) {
        SecurityUserInfo systemUser = buildSystemOperateUser(messageDto);
        if (Objects.isNull(source) || !JHLongUtil.isNotNullOrZero(source.getCreateBy())) {
            log.error("线索聚合来源创建人为空, sourceId={}", Objects.nonNull(source) ? source.getSourceId() : null);
            return systemUser;
        }
        SecurityUserInfo originalUser = SecurityUserInfo.build(
                messageDto.getTenantId(), messageDto.getOrgId(), source.getPersonChargeId());
        SysUser sourceCreator = sysUserService.getOne(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getUserId, SysUser::getRealName)
                .eq(SysUser::getUserId, source.getPersonChargeId()));
        if (Objects.nonNull(sourceCreator)) {
            originalUser.setRealName(sourceCreator.getRealName());
        } else {
            log.error("线索聚合来源创建人不存在, sourceId={}, createBy={}", source.getSourceId(), source.getCreateBy());
        }
        systemUser.setOriginalUser(originalUser);
        return systemUser;
    }

    private void restoreSecurityContext(SecurityUserInfo previousUser) {
        if (Objects.isNull(previousUser)) {
            HuakeSecurityContextHolder.clearContext();
            return;
        }
        HuakeSecurityContextHolder.setContext(previousUser);
    }

    private List<SysUser> resolveAssignUsers(MarketingLeadAggregationSource source) {
        List<Long> assignUserIds = parseLongList(source.getAssignUserIds());
        if (CollUtil.isEmpty(assignUserIds)) {
            return Collections.emptyList();
        }
        List<SysUser> enabledUsers = sysUserService.getEnabledUserByIds(assignUserIds);
        if (CollUtil.isEmpty(enabledUsers)) {
            return Collections.emptyList();
        }
        Map<Long, SysUser> userMap = enabledUsers.stream()
                .filter(user -> Objects.equals(user.getOrgId(), source.getOrgId()))
                .collect(Collectors.toMap(SysUser::getUserId, user -> user, (v1, v2) -> v1));
        List<SysUser> orderedUsers = new ArrayList<>();
        for (Long assignUserId : assignUserIds) {
            SysUser assignUser = userMap.get(assignUserId);
            if (Objects.nonNull(assignUser)) {
                orderedUsers.add(assignUser);
            }
        }
        return orderedUsers;
    }

    private List<SysDept> resolvePublicDepts(MarketingLeadAggregationSource source) {
        List<Long> publicDeptIds = parseLongList(source.getPublicDeptIds());
        if (CollUtil.isEmpty(publicDeptIds)) {
            return Collections.emptyList();
        }
        List<SysDept> enabledDepts = sysDeptService.getEnableDeptByDeptIds(publicDeptIds);
        if (CollUtil.isEmpty(enabledDepts)) {
            return Collections.emptyList();
        }
        Map<Long, SysDept> deptMap = enabledDepts.stream()
                .filter(dept -> Objects.equals(dept.getOrgId(), source.getOrgId()))
                .collect(Collectors.toMap(SysDept::getDeptId, dept -> dept, (v1, v2) -> v1));
        List<SysDept> orderedDepts = new ArrayList<>();
        for (Long publicDeptId : publicDeptIds) {
            SysDept publicDept = deptMap.get(publicDeptId);
            if (Objects.nonNull(publicDept)) {
                orderedDepts.add(publicDept);
            }
        }
        return orderedDepts;
    }

    private SysUser selectAssignUser(MarketingLeadAggregationSource source, List<SysUser> assignUsers,
                                     SecurityUserInfo operateUser) {
        if (CollUtil.isEmpty(assignUsers)) {
            return null;
        }
        int index = nextAssignIndex(source, MarketingLeadAggregationAssignTypeEnum.USER, assignUsers.size(), operateUser);
        return assignUsers.get(index);
    }

    private SysDept selectPublicDept(MarketingLeadAggregationSource source, List<SysDept> publicDepts,
                                     SecurityUserInfo operateUser) {
        if (CollUtil.isEmpty(publicDepts)) {
            return null;
        }
        int index = nextAssignIndex(source, MarketingLeadAggregationAssignTypeEnum.DEPT, publicDepts.size(), operateUser);
        return publicDepts.get(index);
    }

    private int nextAssignIndex(MarketingLeadAggregationSource source, MarketingLeadAggregationAssignTypeEnum assignTypeEnum,
                                int candidateSize, SecurityUserInfo operateUser) {
        if (candidateSize <= 0) {
            return 0;
        }
        long assignCount = assignCountService.nextAssignCount(source.getSourceId(), assignTypeEnum,
                source.getOrgId(), operateUser.getTenantId(), operateUser.getUserId());
        return Math.floorMod(assignCount - 1, candidateSize);
    }

    private BoClueBaseDto buildClueDto(MarketingLeadAggregationStandardLeadDto standardLead,
                                       MarketingLeadAggregationGeoNormalizeResult geoResult,
                                       MarketingLeadAggregationSource source,
                                       MarketingLeadAggregationImportTargetEnum importTargetEnum,
                                       SysUser assignUser) {
        BoClueBaseDto clueDto = new BoClueBaseDto();
        clueDto.setClueType(MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(importTargetEnum)
                ? BoClueTypeEnum.PRIVATE_CLUE.getCode() : BoClueTypeEnum.OPEN_CLUE.getCode());
        clueDto.setStage(BoClueStageEnum.STAGE_TYPE_ONE.getCode());
        clueDto.setTraceStatus(BoClueTraceStatusEnum.TRACE_STATUS_ONE.getCode());
        clueDto.setClueLevel(resolveCustomerLevel(source.getCustomerLevel()));
        clueDto.setClueContent(standardLead.getMessage());
        clueDto.setSourceName(firstNonBlank(source.getSourceAuxName(), source.getSourceName()));
        clueDto.setSourceType(firstNonBlank(source.getSourceName(), resolvePlatformDesc(source.getSourcePlatform())));
        clueDto.setCustomerName(resolveLeadCustomerName(standardLead));
        clueDto.setContactName(resolveContactName(standardLead));
        clueDto.setPhone(standardLead.getPhone());
        clueDto.setEmail(standardLead.getEmail());
        if (Objects.nonNull(standardLead.getGender())) {
            clueDto.setSex(toStringValue(normalizeContactSex(standardLead.getGender())));
        }
        clueDto.setCountryId(toInteger(geoResult.getCountryId()));
        clueDto.setCountryName(geoResult.getCountryName());
        clueDto.setProvinceId(geoResult.getProvinceId());
        clueDto.setProvinceName(geoResult.getProvinceName());
        clueDto.setCityId(geoResult.getCityId());
        clueDto.setCityName(geoResult.getCityName());
        clueDto.setRegionId(toStringValue(geoResult.getRegionId()));
        clueDto.setRegionName(geoResult.getRegionName());
        if (MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(importTargetEnum) && Objects.nonNull(assignUser)) {
            clueDto.setOwnerBy(assignUser.getUserId());
            clueDto.setOwnerName(assignUser.getRealName());
        }
        clueDto.setContactTypeList(buildClueContactTypeList(standardLead));
        return clueDto;
    }

    private CrmCustomerUpsertVo buildCustomerUpsertVo(MarketingLeadAggregationStandardLeadDto standardLead,
                                                      MarketingLeadAggregationGeoNormalizeResult geoResult,
                                                      MarketingLeadAggregationSource source,
                                                      SysUser assignUser) {
        CrmCustomerUpsertVo upsertVo = new CrmCustomerUpsertVo();

        CrmCustomerBaseVo customerBaseVo = new CrmCustomerBaseVo();
        customerBaseVo.setCustomerName(resolveCustomerArchiveName(standardLead));
        customerBaseVo.setDealStatus(CustomerDealStatusEnum.UNSETTLED.getDealStatus());
        customerBaseVo.setTraceStatus(source.getTraceStatus());
        customerBaseVo.setTraceStatusName(resolveTraceStatusName(source));
        customerBaseVo.setCustomerLevel(resolveCustomerLevel(source.getCustomerLevel()));
        customerBaseVo.setCustomerSourceName(firstNonBlank(source.getSourceAuxName(), source.getSourceName()));
        customerBaseVo.setCustomerSourceType(firstNonBlank(source.getSourceName(), resolvePlatformDesc(source.getSourcePlatform())));
        customerBaseVo.setChargeUsers(buildChargeUsers(assignUser));
        upsertVo.setCrmCustomerBase(customerBaseVo);

        CrmCustomerDetailReqVo detailReqVo = new CrmCustomerDetailReqVo();
        detailReqVo.setRegion(geoResult.getRegionId());
        detailReqVo.setRegionName(geoResult.getRegionName());
        detailReqVo.setCountryId(geoResult.getCountryId());
        detailReqVo.setCountryName(geoResult.getCountryName());
        detailReqVo.setProvinceId(geoResult.getProvinceId());
        detailReqVo.setProvinceName(geoResult.getProvinceName());
        detailReqVo.setCityId(geoResult.getCityId());
        detailReqVo.setCityName(geoResult.getCityName());
        detailReqVo.setBusinessAddress(geoResult.getBusinessAddress());
        detailReqVo.setRemarks(standardLead.getMessage());
        upsertVo.setCrmCustomerDetail(detailReqVo);

        SysContactVo contactVo = new SysContactVo();
        contactVo.setModuleName(ModuleConstants.CUSTOMER);
        contactVo.setContactName(resolveContactName(standardLead));
        contactVo.setSex(normalizeContactSex(standardLead.getGender()));
        contactVo.setDuty(standardLead.getDuty());
        if (Validator.isEmail(standardLead.getEmail())) {
            contactVo.setCommonMail(standardLead.getEmail());
        }
        // 平台留言已保存为客户备注，默认联系人不重复保存备注。
        contactVo.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
        contactVo.setContactTypeList(buildCustomerContactTypeList(standardLead));
        upsertVo.setContactList(Collections.singletonList(contactVo));
        return upsertVo;
    }

    private List<BoClueContactTypeValue> buildClueContactTypeList(MarketingLeadAggregationStandardLeadDto standardLead) {
        if (Objects.isNull(standardLead)) {
            return Collections.emptyList();
        }
        Map<String, MAuxiliary> contactAuxMap = sysAuxiliaryService.getContactAuxMap();
        if (CollUtil.isEmpty(contactAuxMap)) {
            return Collections.emptyList();
        }
        List<BoClueContactTypeValue> contactTypeList = new ArrayList<>();
        addClueContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.WECHAT, standardLead.getWechat());
        addClueContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.QQ, standardLead.getQq());
        addClueContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.WHATSAPP, standardLead.getWhatsapp());
        return contactTypeList;
    }

    private void addClueContactType(List<BoClueContactTypeValue> contactTypeList,
                                    Map<String, MAuxiliary> contactAuxMap,
                                    String contactTypeCode,
                                    String value) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        MAuxiliary auxiliary = contactAuxMap.get(contactTypeCode);
        if (Objects.isNull(auxiliary)) {
            log.warn("线索聚合导入线索联系方式缺少辅助资料, contactTypeCode={}", contactTypeCode);
            return;
        }
        BoClueContactTypeValue contactTypeValue = new BoClueContactTypeValue();
        contactTypeValue.setAuxId(auxiliary.getId());
        contactTypeValue.setAuxName(auxiliary.getCnName());
        contactTypeValue.setContactTypeCode(contactTypeCode);
        contactTypeValue.setValue(StrUtil.trim(value));
        contactTypeList.add(contactTypeValue);
    }

    private CrmCustomerUpsertVo buildCustomerDuplicateCheckVo(MarketingLeadAggregationStandardLeadDto standardLead,
                                                              MarketingLeadAggregationGeoNormalizeResult geoResult,
                                                              MarketingLeadAggregationSource source) {
        CrmCustomerUpsertVo upsertVo = buildCustomerUpsertVo(standardLead, geoResult, source, null);
        upsertVo.getCrmCustomerBase().setCustomerId(IdWorker.getId());
        return upsertVo;
    }

    private List<CrmChargeUser> buildChargeUsers(SysUser assignUser) {
        if (Objects.isNull(assignUser)) {
            return Collections.emptyList();
        }
        CrmChargeUser chargeUser = new CrmChargeUser();
        chargeUser.setUserId(assignUser.getUserId());
        chargeUser.setUserName(assignUser.getRealName());
        return Collections.singletonList(chargeUser);
    }

    private List<ContactTypeFiledValue> buildCustomerContactTypeList(MarketingLeadAggregationStandardLeadDto standardLead) {
        if (Objects.isNull(standardLead)) {
            return Collections.emptyList();
        }
        Map<String, MAuxiliary> contactAuxMap = sysAuxiliaryService.getContactAuxMap();
        if (CollUtil.isEmpty(contactAuxMap)) {
            return Collections.emptyList();
        }
        List<ContactTypeFiledValue> contactTypeList = new ArrayList<>();
        addCustomerContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.PHONE, standardLead.getPhone());
        addCustomerContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.WECHAT, standardLead.getWechat());
        addCustomerContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.QQ, standardLead.getQq());
        addCustomerContactType(contactTypeList, contactAuxMap, ContactTypeCodeConstants.WHATSAPP, standardLead.getWhatsapp());
        return contactTypeList;
    }

    private void addCustomerContactType(List<ContactTypeFiledValue> contactTypeList,
                                        Map<String, MAuxiliary> contactAuxMap,
                                        String contactTypeCode,
                                        String value) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        MAuxiliary auxiliary = contactAuxMap.get(contactTypeCode);
        if (Objects.isNull(auxiliary)) {
            log.warn("线索聚合导入联系人联系方式缺少辅助资料, contactTypeCode={}", contactTypeCode);
            return;
        }
        ContactTypeFiledValue contactTypeFiledValue = new ContactTypeFiledValue();
        contactTypeFiledValue.setAuxId(auxiliary.getId());
        contactTypeFiledValue.setAuxName(auxiliary.getCnName());
        contactTypeFiledValue.setContactTypeCode(contactTypeCode);
        contactTypeFiledValue.setValue(StrUtil.trim(value));
        contactTypeList.add(contactTypeFiledValue);
    }

    private Integer normalizeContactSex(Integer gender) {
        if (Objects.equals(gender, GenderTypeEnum.MAN.getVal())) {
            return GenderTypeEnum.MAN.getVal();
        }
        if (Objects.equals(gender, GenderTypeEnum.WOMAN.getVal())) {
            return GenderTypeEnum.WOMAN.getVal();
        }
        if (Objects.equals(gender, GenderTypeEnum.UN_KNOW.getVal())) {
            return GenderTypeEnum.UN_KNOW.getVal();
        }
        return GenderTypeEnum.UN_KNOW.getVal();
    }

    private void markProcessed(MarketingLeadAggregationImportRecord importRecord,
                               Integer resultStatus,
                               String failReason,
                               int deliveryAttempt,
                               Long businessId,
                               String businessCode,
                               Long assignToId,
                               String assignToName,
                               boolean successWritten) {
        updateImportRecord(importRecord, resultStatus, failReason, deliveryAttempt, businessId, businessCode, assignToId, assignToName);
        markSourceResult(importRecord.getSourceId(), resultStatus, successWritten ? new Date() : null, failReason);
    }

    private void updateImportRecord(MarketingLeadAggregationImportRecord importRecord,
                                    Integer resultStatus,
                                    String failReason,
                                    int deliveryAttempt,
                                    Long businessId,
                                    String businessCode,
                                    Long assignToId,
                                    String assignToName) {
        Date now = new Date();
        importRecordMapper.update(null, new LambdaUpdateWrapper<MarketingLeadAggregationImportRecord>()
                .set(MarketingLeadAggregationImportRecord::getLeadName, importRecord.getLeadName())
                .set(MarketingLeadAggregationImportRecord::getContactName, importRecord.getContactName())
                .set(MarketingLeadAggregationImportRecord::getContactPhone, importRecord.getContactPhone())
                .set(MarketingLeadAggregationImportRecord::getContactEmail, importRecord.getContactEmail())
                .set(MarketingLeadAggregationImportRecord::getResultStatus, resultStatus)
                .set(MarketingLeadAggregationImportRecord::getFailReason, failReason)
                .set(MarketingLeadAggregationImportRecord::getBusinessId, businessId)
                .set(MarketingLeadAggregationImportRecord::getBusinessCode, businessCode)
                .set(MarketingLeadAggregationImportRecord::getAssignToId, assignToId)
                .set(MarketingLeadAggregationImportRecord::getAssignToName, assignToName)
                .set(MarketingLeadAggregationImportRecord::getRetryCount, Math.max(deliveryAttempt - 1, 0))
                .set(MarketingLeadAggregationImportRecord::getProcessedTime, now)
                .eq(MarketingLeadAggregationImportRecord::getRecordId, importRecord.getRecordId()));
    }

    private void markFailedByReceiveId(Long receiveId, int deliveryAttempt, String failReason) {
        MarketingLeadAggregationImportRecord importRecord = getImportRecord(receiveId);
        if (Objects.isNull(importRecord)) {
            return;
        }
        updateImportRecord(importRecord, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(),
                failReason, deliveryAttempt, null, null, null, null);
        markSourceResult(importRecord.getSourceId(), MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(), null, failReason);
    }

    private void markSourceResult(Long sourceId, Integer resultStatus, Date successTime, String failReason) {
        if (!JHLongUtil.isNotNullOrZero(sourceId)) {
            return;
        }
        sourceMapper.updateImportResultQuietly(sourceId, resultStatus, successTime);
        if (!Objects.equals(resultStatus, MarketingLeadAggregationImportResultStatusEnum.SUCCESS.getCode())) {
            log.warn("线索聚合导入结果变更, sourceId={}, resultStatus={}, reason={}", sourceId, resultStatus, failReason);
        }
    }

    private boolean shouldFallbackToPublic(BaseResult<?> result) {
        if (Objects.isNull(result) || result.isSuccess()) {
            return false;
        }
        return Objects.equals(result.getCode(), CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS.getCode())
                || Objects.equals(result.getCode(), CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE.getCode())
                || Objects.equals(result.getCode(), CommonConstants.NOT_TRANSLATE_CODE);
    }

    private boolean isCustomerDuplicate(BaseResult<?> result) {
        return Objects.nonNull(result) && !result.isSuccess() && isCustomerDuplicateCode(result.getCode());
    }

    private boolean isCustomerDuplicateCode(int code) {
        return Objects.equals(code, CustomerErrorCode.CUSTOMER_CODE_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_CUSTOMER_NAME_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_CUSTOMER_SHORT_NAME_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_TAXPAYER_NO_EXIST.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_BANK_ACCOUNT_NO_EXIST.getCode())
                || Objects.equals(code, CustomerErrorCode.CONTACT_COMMON_MAIL_IS_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CONTACT_ALTERNATIVE_MAIL_IS_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CONTACT_COMMON_ALTERNATIVE_MAIL_IS_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CONTACT_CONTACT_MAIL_ENABLE_MERGE_IS_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CONTACT_CONTACT_MAIL_OTHER_CUSTOMER_IS_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_DETAIL_CERTIFICATES_NO_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_DETAIL_WEBSITE_EXISTS.getCode())
                || Objects.equals(code, CustomerErrorCode.CUSTOMER_DETAIL_TELEPHONE_EXISTS.getCode());
    }

    private Long resolveUserId(SysUser assignUser) {
        return Objects.isNull(assignUser) ? null : assignUser.getUserId();
    }

    private String resolveUserName(SysUser assignUser) {
        return Objects.isNull(assignUser) ? null : assignUser.getRealName();
    }

    private Integer resolveCustomerLevel(Integer customerLevel) {
        return Objects.nonNull(customerLevel) ? customerLevel : CustomerLevelEnum.THREE.getValue();
    }

    private String resolveTraceStatusName(MarketingLeadAggregationSource source) {
        if (Objects.isNull(source.getTraceStatus())) {
            return null;
        }
        Map<Long, String> traceStatusMap = sysAuxiliaryService.auxiliaryByOrgMap(
                AuxiliaryConstants.CRM_FOLLOW_UP_STATUS, source.getOrgId());
        return traceStatusMap.get(source.getTraceStatus());
    }

    private String resolveLeadName(MarketingLeadAggregationStandardLeadDto standardLead) {
        return firstNonBlank(standardLead.getLeadName(), standardLead.getCustomerName(),
                standardLead.getCompanyName(), standardLead.getContactName(), standardLead.getPlatformLeadId());
    }

    private String resolveImportRecordName(MarketingLeadAggregationImportRecord importRecord,
                                           MarketingLeadAggregationStandardLeadDto standardLead) {
        if (Objects.equals(importRecord.getBusinessType(),
                MarketingLeadAggregationBusinessTypeEnum.CUSTOMER.getCode())) {
            return resolveCustomerArchiveName(standardLead);
        }
        return resolveLeadName(standardLead);
    }

    private String resolveLeadCustomerName(MarketingLeadAggregationStandardLeadDto standardLead) {
        return firstNonBlank(standardLead.getCustomerName(), standardLead.getCompanyName(),
                standardLead.getLeadName(), standardLead.getContactName(), standardLead.getPlatformLeadId());
    }

    private String resolveCustomerArchiveName(MarketingLeadAggregationStandardLeadDto standardLead) {
        return firstNonBlank(standardLead.getCustomerName(), standardLead.getCompanyName(),
                standardLead.getContactName(), standardLead.getLeadName(), standardLead.getPlatformLeadId());
    }

    private String resolveContactName(MarketingLeadAggregationStandardLeadDto standardLead) {
        return firstNonBlank(standardLead.getContactName(), standardLead.getLeadName(),
                standardLead.getCustomerName(), standardLead.getCompanyName(), standardLead.getPlatformLeadId());
    }

    private String resolvePlatformDesc(Integer sourcePlatform) {
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(sourcePlatform);
        return Objects.nonNull(platformEnum) ? platformEnum.getDesc() : null;
    }

    private List<Long> parseLongList(String rawValue) {
        if (StrUtil.isBlank(rawValue)) {
            return Collections.emptyList();
        }
        return StrUtil.splitTrim(rawValue, StrPool.COMMA).stream()
                .filter(StrUtil::isNotBlank)
                .map(Long::valueOf)
                .toList();
    }

    private String buildDuplicateReason(String prefix, List<String> duplicateFields) {
        if (CollUtil.isEmpty(duplicateFields)) {
            return prefix;
        }
        return prefix + "：" + String.join("、", duplicateFields);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private Integer toInteger(Long value) {
        if (Objects.isNull(value)) {
            return null;
        }
        return Math.toIntExact(value);
    }

    private String toStringValue(Integer value) {
        return Objects.isNull(value) ? null : String.valueOf(value);
    }
}
