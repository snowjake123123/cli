package com.huake.erp.edm.clue.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bo.dto.BoBasicsRuleParam;
import com.huake.erp.bo.dto.BoClueAllocationReleaseDto;
import com.huake.erp.bo.dto.BoClueArchivesVo;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.dto.BoClueFilingVo;
import com.huake.erp.bo.dto.BoClueOperateRecordDto;
import com.huake.erp.bo.dto.BoClueRoleDataPermissionVo;
import com.huake.erp.bo.dto.BoDeduplicationRuleParam;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactRecords;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import com.huake.erp.bo.entity.BoClueOperateLog;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.bo.enums.BoClueOperateTypeEnum;
import com.huake.erp.bo.enums.BoCluePrivateSourceEnum;
import com.huake.erp.bo.enums.BoClueStageEnum;
import com.huake.erp.bo.enums.BoClueTraceStatusEnum;
import com.huake.erp.bo.enums.BoClueTypeEnum;
import com.huake.erp.bo.enums.BoDuplicationFieldEnum;
import com.huake.erp.bo.enums.BoReleaseRuleEnum;
import com.huake.erp.bo.enums.BoReleaseTypeEnum;
import com.huake.erp.bo.enums.BoRuleTypeEnum;
import com.huake.erp.bo.vo.BoClueBaseCountVo;
import com.huake.erp.bo.vo.BoClueBaseExportVo;
import com.huake.erp.bo.vo.BoClueBasePageResVo;
import com.huake.erp.bo.vo.BoClueBaseRelationCountVo;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.bo.vo.BoClueContactTypeValueVo;
import com.huake.erp.bo.vo.BoClueOperateRecordVo;
import com.huake.erp.business.dto.BoClueBaseImportData;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.business.vo.BoClueRuleVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerBaseTwoService;
import com.huake.erp.crm.vo.req.CustomerOrderExternalReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CustomerOrderExternalRespVo;
import com.huake.erp.edm.clue.dao.BoClueBaseMapper;
import com.huake.erp.edm.clue.dao.BoClueContactRecordsMapper;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.CustomerSysScheduleReqVo;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysScheduleInfoService;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.springframework.beans.BeanUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.bo.enums.BoClueOperateTypeEnum.DETAILS_CODE;
import static com.huake.erp.bo.enums.BoClueOperateTypeEnum.getOperateContentByCode;
import static com.huake.erp.bo.enums.BoClueStageEnum.getStageEnum;
import static com.huake.erp.bo.enums.BoClueTraceStatusEnum.getTraceStatusEnum;
import static com.huake.erp.common.tools.util.ColumnUtil.isStrictValid;
import static com.huake.erp.common.tools.util.ColumnUtil.replacePlus;
import static com.huake.erp.common.tools.util.DateFormatUtil.beginOfDay;
import static com.huake.erp.common.tools.util.ServletUtils.getResponse;
import static com.huake.erp.model.base.constants.CommonCachePrefix.SEPARATOR;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;

/**
 * @Author: rex
 * @Description: impl
 * @Date: 2025-03-05
 */
@Service("boClueBaseService")
@Slf4j
public class BoClueBaseService extends ServiceImpl<BoClueBaseMapper, BoClueBase> {
    @Resource
    private BoClueOperateRecordService boClueOperateRecordService;
    @Resource
    private BoClueContactTypeValueService boClueContactTypeValueService;
    @Resource
    private BoClueContactRecordsMapper boClueContactRecordsMapper;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private BoClueOperateLogService clueOperateLogService;
    @Resource
    private BoClueRuleService clueRuleService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private BoClueRuleService boClueRuleService;
    @Resource
    private CrmCustomerBaseTwoService customerBaseTwoService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysScheduleInfoService scheduleInfoService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    TransactionDefinition transactionDefinition;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private BatchGetCodeService batchGetCodeService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ImportProgressService importProgressService;
    TransactionStatus transactionStatus = null;

    public Page<BoClueBaseVo> list(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqDto.setOrgId(user.getOrgId());
        if (Objects.nonNull(reqDto.getEndTime())) {
            reqDto.setEndTime(DateUtil.endOfDay(reqDto.getEndTime()));
        }
        handleCustomerStatusList(reqDto);
        Page<BoClueBaseVo> list = new Page<>();
        // clueType=0 时一次完成私海和公海分页，避免分别查询后在内存合并导致分页失真。
        if (BoClueTypeEnum.PRIVATE_CLUE.getCode().equals(reqDto.getClueType())
                || BoClueTypeEnum.ALL_CLUE.getCode().equals(reqDto.getClueType())) {
            list = baseMapper.selectPageList(new Page<>(reqDto.getPageNum(), reqDto.getPageSize()), reqDto);
        }
        if (BoClueTypeEnum.OPEN_CLUE.getCode().equals(reqDto.getClueType())) {
            list = baseMapper.selectPageList(new Page<>(reqDto.getPageNum(), reqDto.getPageSize()), reqDto,
                    BoClueTypeEnum.OPEN_CLUE.getCode());
        }

        List<BoClueBaseVo> records = list.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> clueIds = records.stream().map(BoClueBaseVo::getClueId).toList();
            // 获取客户信息
            List<Long> customerIds = records.stream().filter(Objects::nonNull)
                    .map(BoClueBaseVo::getCustomerId).distinct().toList();
            Map<Long, CrmCustomerListVo> customerMap = customerBaseTwoService.getBaseInfoMap(customerIds, user);
            // 获取联系方式信息
            List<BoClueContactTypeValueVo> contactTypeValueVos = boClueContactTypeValueService.getlist(clueIds);
            Map<Long, List<BoClueContactTypeValueVo>> contactTypeValueMap = contactTypeValueVos.stream()
                    .collect(Collectors.groupingBy(BoClueContactTypeValueVo::getClueId));
            Map<Long, BoClueOperateRecordVo> releaseRecordsMap = new HashMap<>();
            // 混合列表同样需要补充公海线索的最新释放时间。
            boolean includeOpenClue = BoClueTypeEnum.OPEN_CLUE.getCode().equals(reqDto.getClueType())
                    || Objects.equals(NumberConstants.ZERO, reqDto.getClueType());
            if (includeOpenClue) {
                List<Long> openClueIds = records.stream()
                        .filter(clue -> BoClueTypeEnum.OPEN_CLUE.getCode().equals(clue.getClueType()))
                        .map(BoClueBaseVo::getClueId).toList();
                if (CollUtil.isNotEmpty(openClueIds)) {
                    releaseRecordsMap = boClueOperateRecordService.getClueOperateRecord(openClueIds, NumberConstants.THREE, user);
                }
            }
            for (BoClueBaseVo clueBase : records) {
                fillSystemCreateName(clueBase);
                // 设置跟进天数
                if (BoClueTypeEnum.PRIVATE_CLUE.getCode().equals(clueBase.getClueType())) {
                    if (Objects.isNull(clueBase.getLastTraceTime())) {
                        clueBase.setFollowUpDays(DateUtil.between(beginOfDay(clueBase.getCreateTime()), beginOfDay(new Date()), DateUnit.DAY));
                    } else {
                        clueBase.setFollowUpDays(DateUtil.between(beginOfDay(clueBase.getLastTraceTime()), beginOfDay(new Date()), DateUnit.DAY));
                    }
                }
                // 设置客户信息
                if (customerMap.containsKey(clueBase.getCustomerId())) {
                    clueBase.setCustomerListVo(customerMap.get(clueBase.getCustomerId()));
                }
                // 设置联系方式信息
                if (contactTypeValueMap.containsKey(clueBase.getClueId())) {
                    clueBase.setContactTypeList(contactTypeValueMap.get(clueBase.getClueId()));
                }
                // 如果查询公海或混合列表则设置线索释放时间
                if (includeOpenClue && BoClueTypeEnum.OPEN_CLUE.getCode().equals(clueBase.getClueType())
                        && MapUtils.isNotEmpty(releaseRecordsMap) && releaseRecordsMap.containsKey(clueBase.getClueId())) {
                    clueBase.setReleasedTime(releaseRecordsMap.get(clueBase.getClueId()).getCreateTime());
                }
            }
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(BoClueBaseDto dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBase base = dto.toEntity();
        base.setClueId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.BO_CLUE_BASE, BizSourceBillTypeEnum.CLUE,
                base.getClueId(), base.getClueCode(), user.getOrgId(), user.getTenantId());
        base.setClueCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setClueType(BoClueTypeEnum.PRIVATE_CLUE.getCode());
        base.setPrivateSource(BoCluePrivateSourceEnum.CREATE.getCode());
        base.setPrivateSourceTime(new Date());
        base.setOwnerBy(user.getUserId());
        base.setOwnerName(user.getRealName());
        base.setOrgId(user.getOrgId());
        setCustomer(user.getOrgId(), base);
        this.save(base);
        // 保存联系人信息
        boClueContactTypeValueService.saveOrUpdateContact(base.getClueId(), dto.getContactTypeList(), user);
        // 保存文件关联关系
        sysFileService.updateFileRelated(dto.getFileReq(), base.getClueId());
        // 增加线索日志 bo_clue_operate_log
        clueOperateLogService.insertBatch(List.of(base), BoClueOperateTypeEnum.CREATE, BoClueOperateTypeEnum.CREATE.getContent(),
                base.getPrivateSourceTime(), user);
        // 同步客户联系人
        if (Boolean.TRUE.equals(dto.getUpdateContact())) {
            List<SysContactVo> updateContacts = getUpdateContacts(dto);
            if (CollUtil.isNotEmpty(updateContacts)) {
                BaseResult<Object> baseResult = updateCustomerContact(base.getClueId(), updateContacts.get(0));
                if (!baseResult.isSuccess()) {
                    return BaseResult.ofFail(baseResult.errorCode());
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 线索聚合导入保存线索
     *
     * @param dto  线索数据
     * @param user 执行人
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BoClueBase> saveAggregationLead(BoClueBaseDto dto, SecurityUserInfo user) {
        BoClueBase base = dto.toEntity();
        Date now = new Date();
        base.setClueId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.BO_CLUE_BASE, BizSourceBillTypeEnum.CLUE,
                base.getClueId(), base.getClueCode(), user.getOrgId(), user.getTenantId());
        base.setClueCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        if (Objects.isNull(base.getStage())) {
            base.setStage(BoClueStageEnum.STAGE_TYPE_ONE.getCode());
        }
        if (Objects.isNull(base.getTraceStatus())) {
            base.setTraceStatus(BoClueTraceStatusEnum.TRACE_STATUS_ONE.getCode());
        }
        if (Objects.isNull(base.getClueLevel())) {
            base.setClueLevel(CustomerLevelEnum.THREE.getValue());
        }
        if (Objects.equals(base.getClueType(), BoClueTypeEnum.PRIVATE_CLUE.getCode())) {
            base.setPrivateSource(BoCluePrivateSourceEnum.ALLOT.getCode());
        } else {
            base.setPrivateSource(BoCluePrivateSourceEnum.CREATE.getCode());
            base.setOwnerBy(null);
            base.setOwnerName(null);
        }
        base.setPrivateSourceTime(now);
        base.setOrgId(user.getOrgId());
        // 聚合导入由系统异步执行，线索创建人取来源配置的创建人。
        SecurityUserInfo originalUser = Objects.nonNull(user.getOriginalUser()) ? user.getOriginalUser() : user;
        base.setCreateBy(originalUser.getUserId());
        base.setCreateName(originalUser.getRealName());
        setCustomer(user.getOrgId(), base);
        this.save(base);
        boClueContactTypeValueService.saveOrUpdateContact(base.getClueId(), dto.getContactTypeList(), user);
        clueOperateLogService.insertBatch(List.of(base), BoClueOperateTypeEnum.CREATE,
                BoClueOperateTypeEnum.CREATE.getContent(), now, user);
        return BaseResult.ofSuccess(base);
    }

    /**
     * 修改线索信息，并在首次关联客户时登记已有联系记录的跟进事实。
     *
     * @param dto 线索修改内容
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(BoClueBaseDto dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("修改线索开始，clueId={}", dto.getClueId());
        BoClueBase base = dto.toEntity();
        base.setOrgId(user.getOrgId());
        // 1. 锁定并校验线索，避免并发修改重复触发首次关联。
        BoClueBase lockedBase = this.getOne(new LambdaQueryWrapper<BoClueBase>()
                .eq(BoClueBase::getClueId, base.getClueId())
                .eq(BoClueBase::getOrgId, user.getOrgId())
                .eq(BoClueBase::getTenantId, user.getTenantId())
                .last("for update"));
        if (Objects.isNull(lockedBase)) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        // 增加线索日志 bo_clue_operate_log
        BoClueBaseVo baseInfo = this.info(base.getClueId());
        this.isDataPermissions(List.of(baseInfo.getClueId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        // 保存文件关联关系
        sysFileService.updateFileRelated(dto.getFileReq(), base.getClueId());
        clueOperateLogService.updateBatch(baseInfo, dto,
                BoClueOperateTypeEnum.MODIFY, new Date(), user, null, true);
        boClueContactTypeValueService.saveOrUpdateContact(base.getClueId(), dto.getContactTypeList(), user);
        setCustomer(user.getOrgId(), base);
        // 2. 保存关联后，将原有联系记录按本次关联时间登记为客户跟进。
        boolean firstCustomerAssociation = !JHLongUtil.isNotNullOrZero(lockedBase.getCustomerId())
                && JHLongUtil.isNotNullOrZero(base.getCustomerId());
        Date associationAt = firstCustomerAssociation ? new Date() : null;
        boolean updated = this.updateById(base);
        if (updated && firstCustomerAssociation) {
            List<BoClueContactRecords> records = boClueContactRecordsMapper.selectList(
                    new LambdaQueryWrapper<BoClueContactRecords>()
                    .eq(BoClueContactRecords::getClueId, base.getClueId())
                    .eq(BoClueContactRecords::getOrgId, user.getOrgId())
                    .eq(BoClueContactRecords::getTenantId, user.getTenantId())
                    .eq(BoClueContactRecords::getDeleteFlag, NumberConstants.ZERO));
            crmFollowedUpCommonService.recordClueContactsOnAssociation(
                    records, base.getCustomerId(), associationAt, user.getUserId());
        }
        // 同步客户联系人
        if (Boolean.TRUE.equals(dto.getUpdateContact())) {
            List<SysContactVo> updateContacts = getUpdateContacts(dto);
            if (CollUtil.isNotEmpty(updateContacts)) {
                BaseResult<Object> baseResult = updateCustomerContact(base.getClueId(), updateContacts.get(0));
                if (!baseResult.isSuccess()) {
                    log.warn("修改线索时同步客户联系人失败，clueId={}, errorCode={}",
                            base.getClueId(), baseResult.errorCode());
                    return BaseResult.ofFail(baseResult.errorCode());
                }
            }
        }
        log.info("修改线索完成，clueId={}, firstCustomerAssociation={}",
                base.getClueId(), firstCustomerAssociation);
        return BaseResult.ofSuccess();
    }

    public BoClueBaseVo info(long id) {
        BoClueBase boClueBase = this.getById(id);
        if (Objects.isNull(boClueBase)) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueOperateRecordDto reqDto = new BoClueOperateRecordDto();
        reqDto.setOrgId(user.getOrgId());
        reqDto.setTenantId(user.getTenantId());
        reqDto.setClueIds(List.of(boClueBase.getClueId()));
        reqDto.setOperateType(NumberConstants.ONE);
        List<BoClueOperateRecordVo> operateRecord = boClueOperateRecordService.getBaseMapper().getLatestOperateRecords(reqDto);
        BoClueBaseVo boClueBaseVo = BoClueBaseVo.fromEntity(boClueBase);
        boClueBaseVo.setOperateRecordId(CollectionUtils.isNotEmpty(operateRecord) ? operateRecord.get(NumberConstants.ZERO).getId() : null);
        boClueBaseVo.setFilingCustomer(checkFilingCustomer(boClueBase.getCustomerId(), user.getOrgId()));
        if (Objects.nonNull(boClueBaseVo.getCustomerId())) {
            List<CrmCustomerBase> customerBaseList = customerBaseTwoService.getCustomerBaseList(List.of(boClueBaseVo.getCustomerId()), user.getOrgId());
            if (CollUtil.isNotEmpty(customerBaseList)) {
                List<CrmCustomerListVo> crmCustomerListVos = customerBaseList.stream().map(c -> {
                    CrmCustomerListVo crmCustomerListVo = new CrmCustomerListVo();
                    BeanUtil.copyProperties(c, crmCustomerListVo);
                    return crmCustomerListVo;
                }).toList();
                boClueBaseVo.setCustomerListVo(crmCustomerListVos.get(0));
                boClueBaseVo.setCustomerName(crmCustomerListVos.get(0).getCustomerName());
            }
        }
        List<BoClueContactTypeValueVo> contactTypeValueVos = boClueContactTypeValueService.getlist(Lists.newArrayList(id));
        if (boClueBaseVo.getClueType().equals(BoClueTypeEnum.OPEN_CLUE.getCode())) {
            boClueBaseVo.setEmail(dataMark(boClueBase.getEmail()));
            if (StrUtil.isNotEmpty(boClueBase.getPhone())) {
                boClueBaseVo.setPhone(boClueBase.getPhone().contains("-") ?
                        boClueBase.getPhone().split("-")[0] + "-" + dataMark(boClueBase.getPhone().split("-")[1]) : dataMark(boClueBase.getPhone()));
            }
            contactTypeValueVos.forEach(contactTypeValueVo -> contactTypeValueVo.setValue(dataMark(contactTypeValueVo.getValue())));
        }
        boClueBaseVo.setContactTypeList(contactTypeValueVos);
        return boClueBaseVo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BoClueBase> boClueBaseList = this.getBoClueInfoList(ids, null, user);
        this.isDataPermissions(ids, NumberConstants.ONE,
                EdmErrorCode.ONLY_CREATOR_OR_SUPERVISOR_CAN_PERFORM);
        BoClueBase clueInfo = new BoClueBase();
        clueInfo.setDeleteFlag(NumberConstants.ONE);
        clueInfo.setOrgId(user.getOrgId());
        clueInfo.setTenantId(user.getTenantId());
        clueInfo.setUpdateBy(user.getUserId());
        baseMapper.batchDeleteFlag(ids, clueInfo);
        // 增加线索日志 bo_clue_operate_log
        clueOperateLogService.insertBatch(boClueBaseList, BoClueOperateTypeEnum.DELETE, BoClueOperateTypeEnum.DELETE.getContent(),
                new Date(), user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void clueStateSwitching(BoClueBaseDto dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBase base = dto.toEntity();
        // 增加线索日志 bo_clue_operate_log
        BoClueBaseVo baseInfo = this.info(base.getClueId());
        this.isDataPermissions(List.of(base.getClueId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        setStageStatus(base, baseInfo, dto, user);
        clueOperateLogService.updateBatch(baseInfo, dto,
                BoClueOperateTypeEnum.MODIFY, new Date(), user, List.of(SEPARATOR + NumberConstants.ZERO, SEPARATOR + NumberConstants.ONE), false);
        base.setUpdateBy(user.getUserId());
        baseMapper.updateByPrimaryKeySelective(base);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doAllocation(BoClueAllocationReleaseDto condition) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //线索分配 分配人 、所属人赋值
        BoClueBase clueInfo = new BoClueBase();
        clueInfo.setAllotBy(user.getUserId());
        clueInfo.setAllotName(user.getRealName());
        clueInfo.setOwnerBy(condition.getOwnerBy());
        clueInfo.setOwnerName(condition.getOwnerName());
        clueInfo.setOrgId(user.getOrgId());
        clueInfo.setTenantId(user.getTenantId());
        clueInfo.setPrivateSource(BoCluePrivateSourceEnum.ALLOT.getCode());
        clueInfo.setPrivateSourceTime(new Date());
        clueInfo.setUpdateBy(user.getUserId());
        List<BoClueBase> clueIdList = this.getBoClueInfoList(condition.getClueIdList(), null, user);
        // 增加线索分配记录 bo_clue_allocation_records
        boClueOperateRecordService.insertBatch(clueIdList, condition.getOwnerBy(),
                condition.getOwnerName(), clueInfo.getPrivateSourceTime(), user, NumberConstants.ONE);
        Boolean isType = clueIdList.get(0).getClueType() == NumberConstants.TWO;
        //线索私海才走所属人权限
        if (!isType) {
            this.isDataPermissions(condition.getClueIdList(), NumberConstants.TWO,
                    EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        }
        // 增加线索日志 bo_clue_operate_log
        String operateContent = isType ? "线索公海->" + clueInfo.getOwnerName() :
                getOperateContentByCode(BoClueOperateTypeEnum.ASSIGN.getCode(),
                        !Objects.isNull(user.getRealName()) ? user.getRealName() : "",
                        !Objects.isNull(condition.getOwnerName()) ? condition.getOwnerName() : "");
        clueOperateLogService.insertBatch(clueIdList, BoClueOperateTypeEnum.ASSIGN, operateContent, clueInfo.getPrivateSourceTime(), user);
        clueInfo.setClueType(BoClueTypeEnum.PRIVATE_CLUE.getCode());
        baseMapper.batchUpdateOwner(condition.getClueIdList(), clueInfo);
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        List<String> customerCodeList = Lists.newArrayList();
        clueIdList.forEach(obj -> {
            if (StringUtils.isNotBlank(obj.getClueCode())) {
                customerCodeList.add(obj.getClueCode());
                messageJumpParamVos.add(new MessageJumpParamVo(obj.getClueId(), BizSourceBillTypeEnum.CLUE.getValue(), obj.getClueCode(), obj.getCreateBy()));
            }
        });
        Object[] contentParams = {CharSequenceUtil.join(StrPool.COMMA, customerCodeList)};
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(condition.getOwnerBy()), user.getTenantId(), user.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.BO_CLUE_BASE_RECORD_MSG, pushParam);
        log.info("商机线索 接收人：{}", condition.getOwnerBy());
    }

    /**
     * 新增前根据判重规则校验重复
     *
     * @param clueBaseDto 线索
     * @return {@link List }<{@link String }>
     */
    public List<String> checkDuplicate(BoClueBaseDto clueBaseDto) {
        List<String> duplicateList = new ArrayList<>();
        if (StrUtil.isNotEmpty(clueBaseDto.getCustomerName()) || StrUtil.isNotEmpty(clueBaseDto.getContactName())
                || StrUtil.isNotEmpty(clueBaseDto.getEmail()) || StrUtil.isNotEmpty(clueBaseDto.getPhone())) {
            SecurityUserInfo user = SecurityUtil.getUser();
            // 查询判重规则
            BoDeduplicationRuleParam deduplicationRule = getDuplicateRule(user.getOrgId());
            if (Objects.isNull(deduplicationRule)) {
                return duplicateList;
            }
            // 设置判重字段
            Map<String, Object> duplicationFields = new HashMap<>();
            Map<String, BoDuplicationFieldEnum> duplicationEnums = new HashMap<>();
            for (BoDuplicationFieldEnum fieldEnum : deduplicationRule.getFieldEnums()) {
                String value = BeanUtil.getProperty(clueBaseDto, fieldEnum.getField());
                if (StrUtil.isNotEmpty(value)) {
                    duplicationFields.put(fieldEnum.getColumn(), value);
                    duplicationEnums.put(fieldEnum.getField(), fieldEnum);
                }
            }
            if (CollUtil.isEmpty(duplicationFields)) {
                return duplicateList;
            }
            clueBaseDto.setDuplicationFields(duplicationFields);
            // 设置判重时间
            clueBaseDto.setDuplicationTime(DateUtil.endOfDay(DateUtil.offsetDay(new Date(), -deduplicationRule.getDays())));
            List<BoClueBase> boClueBases = baseMapper.checkDuplicate(clueBaseDto, user.getOrgId());
            Set<BoDuplicationFieldEnum> duplicationFieldEnums = new HashSet<>();
            for (BoClueBase boClueBase : boClueBases) {
                for (Map.Entry<String, BoDuplicationFieldEnum> entry : duplicationEnums.entrySet()) {
                    String duplicationValue = BeanUtil.getProperty(clueBaseDto, entry.getKey());
                    if (StrUtil.isNotEmpty(duplicationValue)) {
                        if (duplicationValue.equals(BeanUtil.getProperty(boClueBase, entry.getKey()))) {
                            duplicationFieldEnums.add(entry.getValue());
                        }
                    }
                    if (CollUtil.isNotEmpty(duplicationFieldEnums) && duplicationFieldEnums.size() == duplicationEnums.size()) {
                        return duplicationFieldEnums.stream().sorted(Comparator.comparingInt(BoDuplicationFieldEnum::getCode)).map(BoDuplicationFieldEnum::getDesc).toList();
                    }
                }
            }
            return duplicationFieldEnums.stream().sorted(Comparator.comparingInt(BoDuplicationFieldEnum::getCode)).map(BoDuplicationFieldEnum::getDesc).toList();
        }
        return duplicateList;
    }

    /**
     * 校验联系人是否需要同步
     *
     * @param dto 线索
     * @return {@link Boolean }
     */
    public Boolean checkContact(BoClueBaseDto dto) {
        // 获取需要同步的联系人
        List<SysContactVo> updateContacts = getUpdateContacts(dto);
        return CollUtil.isNotEmpty(updateContacts);
    }

    /**
     * 获取需要同步的联系人
     *
     * @param dto 线索
     * @return {@link List }<{@link SysContactVo }>
     */
    public List<SysContactVo> getUpdateContacts(BoClueBaseDto dto) {
        // 参数校验
        if (Objects.isNull(dto.getCustomerId()) || Objects.nonNull(dto.getContactId()) || StrUtil.isEmpty(dto.getContactName()) ||
                StrUtil.isEmpty(dto.getPhone()) || StrUtil.isEmpty(dto.getEmail()) || CollUtil.isEmpty(dto.getContactTypeList())) {
            return Collections.emptyList();
        }

        // 查询客户下的所有联系人
        List<SysContactVo> customerContacts = sysContactService.getContactAndFieldValueByModuleIds(
                Lists.newArrayList(dto.getCustomerId()));
        if (CollUtil.isEmpty(customerContacts)) {
            return Collections.emptyList();
        }
        // 判断客户是否存在同名联系人
        List<SysContactVo> sameNameContacts = customerContacts.stream()
                .filter(c -> Objects.equals(c.getContactName(), dto.getContactName()))
                .collect(Collectors.toList());

        List<SysContactVo> needUpdateContacts = new ArrayList<>();
        if (CollUtil.isNotEmpty(sameNameContacts)) {
            // 情况2：需要同步已有联系人
            for (SysContactVo customerContact : sameNameContacts) {
                // 判断常用邮箱是否不一样
                if (!Objects.equals(customerContact.getCommonMail(), dto.getEmail())) {
                    customerContact.setContactName(dto.getEmail());
                    customerContact.setCommonMailDomain(null);
                }
                // 收集需要更新的联系方式
                List<ContactTypeFiledValue> needUpdateContactTypes = new ArrayList<>();
                // 判断联系电话是否不一样
                Optional<ContactTypeFiledValue> notExistPhone = customerContact.getContactTypeList().stream()
                        .filter(t -> Objects.equals(ContactTypeCodeConstants.PHONE, t.getContactTypeCode()) && !Objects.equals(t.getValue(), dto.getPhone()))
                        .findFirst();
                notExistPhone.ifPresent(needUpdateContactTypes::add);
                // 遍历线索联系方式
                for (BoClueContactTypeValue clueContactTypeValue : dto.getContactTypeList()) {
                    Long auxId = clueContactTypeValue.getAuxId();
                    String value = clueContactTypeValue.getValue();
                    // 检查客户是否已有该联系方式
                    Optional<ContactTypeFiledValue> existingType = customerContact.getContactTypeList().stream()
                            .filter(t -> Objects.equals(t.getAuxId(), auxId))
                            .findFirst();
                    if (existingType.isEmpty()) {
                        // 客户没有该类型，需要新增
                        needUpdateContactTypes.add(buildContactType(clueContactTypeValue));
                    } else {
                        if (!Objects.equals(existingType.get().getValue(), value)) {
                            // 客户已有但值不同，需要更新
                            needUpdateContactTypes.add(buildContactType(clueContactTypeValue));
                        }
                    }
                }
                if (CollUtil.isNotEmpty(needUpdateContactTypes)) {
                    // 构建需要同步的联系人对象（保留客户原有ID）
                    SysContactVo updateContact = new SysContactVo();
                    BeanUtil.copyProperties(customerContact, updateContact);
                    updateContact.setContactTypeList(needUpdateContactTypes);
                    needUpdateContacts.add(updateContact);
                }
            }
        }
        return needUpdateContacts;
    }

    private ContactTypeFiledValue buildContactType(BoClueContactTypeValue clueContactTypeValue) {
        ContactTypeFiledValue contactTypeFiledValue = new ContactTypeFiledValue();
        contactTypeFiledValue.setAuxId(clueContactTypeValue.getAuxId());
        contactTypeFiledValue.setAuxName(clueContactTypeValue.getAuxName());
        contactTypeFiledValue.setValue(clueContactTypeValue.getValue());
        contactTypeFiledValue.setContactTypeCode(clueContactTypeValue.getContactTypeCode());
        contactTypeFiledValue.setModuleName(ModuleConstants.CUSTOMER);
        return contactTypeFiledValue;
    }

    @Transactional(rollbackFor = Exception.class)
    public void doRelease(List<Long> clueIds, BoReleaseTypeEnum releaseTypeEnum, SecurityUserInfo user) {
        // 查询私海线索
        BoClueBasePageReqDto reqDto = new BoClueBasePageReqDto();
        reqDto.setClueIds(clueIds);
        reqDto.setClueType(BoClueTypeEnum.PRIVATE_CLUE.getCode());
        reqDto.setOrgId(user.getOrgId());
        List<BoClueBase> clueBases = baseMapper.selectClueList(reqDto);
        // 校验线索
        checkRelease(clueIds, clueBases);
        Date now = new Date();
        // 增加线索日志 bo_clue_operate_log
        clueOperateLogService.insertBatch(clueBases, BoClueOperateTypeEnum.RELEASE, BoClueOperateTypeEnum.RELEASE.getContent(), now, user);
        // 增加线索分配日志 bo_clue_allocation_records
        boClueOperateRecordService.insertBatch(clueBases, releaseTypeEnum, now, user);
        // 修改线索类型为公海、线索私海来源清空、所属人清空、
        baseMapper.releaseOpenClue(clueIds, now, user.getUserId(), user.getOrgId(), user.getTenantId());
    }

    /**
     * 校验释放线索
     *
     * @param clueIds   线索id集合
     * @param clueBases 线索集合
     */
    private void checkRelease(List<Long> clueIds, List<BoClueBase> clueBases) {
        if (clueBases.size() != clueIds.size()) {
            throw new ServiceException(EdmErrorCode.NO_PRIVATE_CLUE_CAN_NOT_RELEASE);
        }
    }

    /**
     * 查询创建线索未分配的线索
     *
     * @param orgId     所属机构
     * @param tenantId  所属租户
     * @param queryDate 查询日期
     * @return {@link List }<{@link Long }>
     */
    public List<Long> getReleaseClueIds(BoReleaseRuleEnum releaseRuleEnum, Date queryDate, List<Integer> privateSource, Long orgId, Long tenantId) {
        List<BoClueBase> createNoAllotClues = baseMapper.getReleaseClueIds(releaseRuleEnum.getCode(), queryDate, privateSource, orgId, tenantId);
        if (CollUtil.isEmpty(createNoAllotClues)) {
            return Collections.emptyList();
        }
        return createNoAllotClues.stream().map(BoClueBase::getClueId).collect(Collectors.toList());
    }

    /**
     * 查询获取N天，未跟进的私海线索
     *
     * @param orgId     所属机构
     * @param tenantId  所属租户
     * @param queryDate 查询日期
     * @return {@link List }<{@link Long }>
     */
    public List<Long> selectReceiveNoFollow(Long orgId, Long tenantId, Date queryDate) {
        return baseMapper.selectReceiveNoFollow(orgId, tenantId, queryDate);
    }

    /**
     * 相关线索列表
     *
     * @param reqDto 请求dto
     * @return {@link Page }<{@link BoClueBasePageResVo }>
     */
    public Page<BoClueBasePageResVo> relationList(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<BoClueBasePageResVo> page = new Page<>(reqDto.getPageNum(), reqDto.getPageSize());
        // 查询判重规则
        BoDeduplicationRuleParam deduplicationRule = getDuplicateRule(user.getOrgId());
        if (Objects.isNull(deduplicationRule)) {
            return page;
        }
        handleRelationPageReqDto(reqDto, deduplicationRule, user);
        if (CollUtil.isEmpty(reqDto.getDuplicationFields())) {
            return page;
        }
        //设置sys用户名称
        return this.relationSetUserName(baseMapper.relationList(page, reqDto));
    }

    public Page<BoClueBasePageResVo> relationSetUserName(Page<BoClueBasePageResVo> page) {
        List<BoClueBasePageResVo> records = page.getRecords();
        Set<Long> userList = new HashSet<>(records.size() * NumberConstants.THREE);
        if (CollUtil.isNotEmpty(records)) {
            userList.addAll(records.stream().filter(Objects::nonNull).map(BoClueBasePageResVo::getCreateBy).filter(Objects::nonNull).toList());
            userList.addAll(records.stream().filter(Objects::nonNull).map(BoClueBasePageResVo::getOwnerBy).filter(Objects::nonNull).toList());
            userList.addAll(records.stream().filter(Objects::nonNull).map(BoClueBasePageResVo::getAllotBy).filter(Objects::nonNull).toList());
        }
        if (!userList.isEmpty()) {
            Map<Long, String> customerMap = sysUserService.getUserByIds(userList).stream()
                    .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
            page.getRecords().forEach(obj -> {
                if (!Objects.isNull(obj) && MapUtils.isNotEmpty(customerMap) && customerMap.containsKey(obj.getCreateBy())) {
                    obj.setCreateName(customerMap.get(obj.getCreateBy()));
                }
                if (!Objects.isNull(obj) && MapUtils.isNotEmpty(customerMap) && customerMap.containsKey(obj.getOwnerBy())) {
                    obj.setOwnerName(customerMap.get(obj.getOwnerBy()));
                }
                if (!Objects.isNull(obj) && MapUtils.isNotEmpty(customerMap) && customerMap.containsKey(obj.getAllotBy())) {
                    obj.setAllotName(customerMap.get(obj.getAllotBy()));
                }
            });
        }
        return page;
    }

    /**
     * 相关线索所属人漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> relationFunnelOwner(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询判重规则
        BoDeduplicationRuleParam deduplicationRule = getDuplicateRule(user.getOrgId());
        if (Objects.isNull(deduplicationRule)) {
            return Collections.emptyList();
        }
        handleRelationPageReqDto(reqDto, deduplicationRule, user);
        if (CollUtil.isEmpty(reqDto.getDuplicationFields())) {
            return Collections.emptyList();
        }
        List<DownListVo> downListVos = baseMapper.relationFunnelOwner(reqDto);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(downListVos)) {
            for (DownListVo downListVo : downListVos) {
                if (downListVo.getId() == -2) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return downListVos;
    }

    /**
     * 相关线索所属人漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> relationFunnelAllot(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询判重规则
        BoDeduplicationRuleParam deduplicationRule = getDuplicateRule(user.getOrgId());
        if (Objects.isNull(deduplicationRule)) {
            return Collections.emptyList();
        }
        handleRelationPageReqDto(reqDto, deduplicationRule, user);
        if (CollUtil.isEmpty(reqDto.getDuplicationFields())) {
            return Collections.emptyList();
        }
        List<DownListVo> downListVos = baseMapper.relationFunnelAllot(reqDto);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(downListVos)) {
            for (DownListVo downListVo : downListVos) {
                if (downListVo.getId() == -2) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return downListVos;
    }

    public Long relationClueCount(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询判重规则
        BoDeduplicationRuleParam deduplicationRule = getDuplicateRule(user.getOrgId());
        if (Objects.isNull(deduplicationRule)) {
            return NumberConstants.LONG_ZERO;
        }
        handleRelationPageReqDto(reqDto, deduplicationRule, user);
        if (CollUtil.isEmpty(reqDto.getDuplicationFields())) {
            return NumberConstants.LONG_ZERO;
        }
        return baseMapper.relationClueCount(reqDto);
    }

    /**
     * 处理客户类型
     *
     * @param reqDto 请求参数
     */
    private void handleCustomerStatusList(BoClueBasePageReqDto reqDto) {
        List<Integer> customerStatusList = reqDto.getCustomerStatusList();
        if (CollUtil.isNotEmpty(customerStatusList)) {
            // 如果包含了无
            if (customerStatusList.contains(2)) {
                if (customerStatusList.size() == 1) {
                    reqDto.setCustomerStatusList(null);
                }
                reqDto.setNoCustomer(Boolean.TRUE);
            }
            if (customerStatusList.contains(1)) {
                reqDto.getCustomerStatusList().addAll(Lists.newArrayList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                        CustomerStatusEnum.BLACK_LIST.getValue()));
            }
        }
        reqDto.setSourceTypes(convertNullValue(reqDto.getSourceTypes()));
    }

    private void handleRelationPageReqDto(BoClueBasePageReqDto reqDto, BoDeduplicationRuleParam deduplicationRule, SecurityUserInfo user) {
        // 查询当前的线索
        BoClueBase clueBase = getOne(new LambdaQueryWrapper<BoClueBase>()
                .eq(BoClueBase::getClueId, reqDto.getClueId())
                .select(BoClueBase::getClueId, BoClueBase::getCustomerName, BoClueBase::getContactName,
                        BoClueBase::getEmail, BoClueBase::getPhone));
        if (Objects.isNull(clueBase)) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        // 排除当前线索
        reqDto.setExcludeClueIds(Lists.newArrayList(clueBase.getClueId()));
        // 设置判重字段
        Map<String, Object> duplicationFields = new HashMap<>();
        for (BoDuplicationFieldEnum fieldEnum : deduplicationRule.getFieldEnums()) {
            String value = BeanUtil.getProperty(clueBase, fieldEnum.getField());
            if (StrUtil.isNotEmpty(value)) {
                duplicationFields.put(fieldEnum.getColumn(), value);
            }
        }
        if (CollUtil.isNotEmpty(duplicationFields)) {
            reqDto.setDuplicationFields(duplicationFields);
        }
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
    }

    private BoDeduplicationRuleParam getDuplicateRule(Long orgId) {
        // 查询判重规则
        BoClueRuleVo clueRule = clueRuleService.getClueRuleByType(BoRuleTypeEnum.DEDUPLICATION_RULE, orgId);
        if (Objects.isNull(clueRule)) {
            return null;
        }
        BoDeduplicationRuleParam deduplicationRule = clueRule.getDeduplicationRule();
        List<Integer> fields = deduplicationRule.getFields();
        if (CollUtil.isEmpty(fields)) {
            return null;
        }
        deduplicationRule.setFieldEnums(fields.stream().map(BoDuplicationFieldEnum::getDuplicationFieldByCode).collect(Collectors.toList()));
        return deduplicationRule;
    }

    /**
     * 关联项数量统计
     *
     * @param reqDto 请求参数
     * @return {@link BoClueBaseRelationCountVo }
     */
    public BoClueBaseRelationCountVo relationCount(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBaseRelationCountVo relationCountVo = new BoClueBaseRelationCountVo();
        // 日程数量
        CustomerSysScheduleReqVo pageVo = new CustomerSysScheduleReqVo();
        pageVo.setBusinessType(BizSourceBillTypeEnum.CLUE.getValue());
        pageVo.setCustomerId(reqDto.getClueId());
        long scheduleCount = scheduleInfoService.getScheduleCount(pageVo);
        relationCountVo.setScheduleCount(scheduleCount);
        // 线索日志数量
        long operateLogCount = clueOperateLogService.count(new LambdaQueryWrapper<BoClueOperateLog>()
                .in(BoClueOperateLog::getOperateType, DETAILS_CODE)
                .eq(BoClueOperateLog::getClueId, reqDto.getClueId())
                .eq(BoClueOperateLog::getOrgId, user.getOrgId()));
        relationCountVo.setOperateLogCount(operateLogCount);
        // 相关线索数量
        Long relationClueCount = relationClueCount(reqDto);
        relationCountVo.setRelationCount(relationClueCount);
        return relationCountVo;
    }

    /**
     * 领取线索方法
     * <p>
     * 该方法用于让用户从线索列表中领取指定的线索每条线索在被领取前都会进行存在性和状态检查
     * 如果线索不存在或已经由当前用户领取，则会抛出相应的异常否则，线索将被标记为当前用户所有，
     * 并记录领取操作的日志
     *
     * @param ids 包含要领取的线索ID的列表
     * @throws ServiceException 如果线索不存在或已经由当前用户领取，则抛出此异常
     */
    public List<BoClueBase> claim(List<Long> ids) {
        // 获取当前用户信息
        SecurityUserInfo user = SecurityUtil.getUser();
        // 根据线索规则，判断是否可以领取,首先查询线索规则设置的是 N 天,
        // 若线索创建人是领取人,点击领取提示：释放时间「 N 」天内，创建人不允许领取
        // 若线索原所属人是领取人,提示：释放时间「 N 」天内,线索原所属人不允许领取
        List<BoClueBase> clueBases = list(new LambdaQueryWrapper<BoClueBase>()
                .in(BoClueBase::getClueId, ids));
        // 查询当前组织的线索领取规则
        BoClueRuleVo receiveRuleVo = boClueRuleService.getClueRuleByType(BoRuleTypeEnum.RECEIVE_RULE, user.getOrgId());
        if (receiveRuleVo != null && receiveRuleVo.getReceiveRule() != null) {
            int releaseDays = 0, createDays = 0;
            for (BoBasicsRuleParam param : receiveRuleVo.getReceiveRule()) {
                if (param.getEnabled() && param.getType() == 6) {
                    releaseDays = param.getDays();
                }
                if (param.getEnabled() && param.getType() == 5) {
                    createDays = param.getDays();
                }
            }
            //遍历线索列表处理规则判断
            for (BoClueBase clueBase : clueBases) {
                BoClueOperateRecord boClueReleaseRecord = boClueOperateRecordService.getOne(
                        new LambdaQueryWrapper<BoClueOperateRecord>()
                                .eq(BoClueOperateRecord::getOperateType, NumberConstants.THREE)
                                .eq(BoClueOperateRecord::getClueId, clueBase.getClueId())
                                .orderByDesc(BoClueOperateRecord::getCreateTime)
                                .last("limit 1"));
                if (Objects.nonNull(boClueReleaseRecord)) {
                    // 检查线索创建人是否是领取人
                    if (Objects.equals(clueBase.getCreateBy(), user.getUserId())) {
                        // 检查是否在释放时间内
                        if (createDays > 0 && isWithinReleaseTime(boClueReleaseRecord.getCreateTime(), createDays)) {
                            throw new ServiceException(EdmErrorCode.RELEASE_CREATOR_IS_NOT_ALLOWED_TO_CLAIM, createDays);
                        }
                    }

                    // 检查线索原所属人是否是领取人
                    if (Objects.equals(boClueReleaseRecord.getOperateBy(), user.getUserId())) {
                        // 检查是否在释放时间内
                        if (releaseDays > 0 && isWithinReleaseTime(boClueReleaseRecord.getCreateTime(), releaseDays)) {
                            throw new ServiceException(EdmErrorCode.CLUE_ORIGINAL_OWNER_IS_NOT_ALLOWED_TO_CLAIM, releaseDays);
                        }
                    }
                }
            }
        }
        // 符合领取规则后，遍历线索列表处理领取逻辑
        Date now = new Date();
        BoClueBase clueInfo = new BoClueBase();
        clueInfo.setOwnerBy(user.getUserId());
        clueInfo.setOwnerName(user.getRealName());
        clueInfo.setOrgId(user.getOrgId());
        clueInfo.setTenantId(user.getTenantId());
        clueInfo.setPrivateSource(BoCluePrivateSourceEnum.RECEIVE.getCode());
        clueInfo.setPrivateSourceTime(now);
        clueInfo.setClueType(BoClueTypeEnum.PRIVATE_CLUE.getCode());
        clueInfo.setUpdateBy(user.getUserId());
        baseMapper.batchUpdateOwner(ids, clueInfo);
        // 保存线索操作日志
        clueOperateLogService.insertBatch(clueBases, BoClueOperateTypeEnum.CLAIM, BoClueOperateTypeEnum.CLAIM.getContent(), now, user);
        // 增加线索领取表 bo_clue_allocation_records
        boClueOperateRecordService.insertBatch(clueBases, user.getUserId(),
                user.getRealName(), now, user, NumberConstants.TWO);
        return clueBases;
    }

    public List<BoClueBase> claimAuth(List<Long> ids) {
        // 获取当前用户信息
        SecurityUserInfo user = SecurityUtil.getUser();
        // 根据线索规则，判断是否可以领取,首先查询线索规则设置的是 N 天,
        // 若线索创建人是领取人,点击领取提示：释放时间「 N 」天内，创建人不允许领取
        // 若线索原所属人是领取人,提示：释放时间「 N 」天内,线索原所属人不允许领取
        List<BoClueBase> clueBases = list(new LambdaQueryWrapper<BoClueBase>()
                .in(BoClueBase::getClueId, ids));
        // 查询当前组织的线索领取规则
        BoClueRuleVo receiveRuleVo = boClueRuleService.getClueRuleByType(BoRuleTypeEnum.RECEIVE_RULE, user.getOrgId());
        if (receiveRuleVo != null && receiveRuleVo.getReceiveRule() != null) {
            int releaseDays = 0;
            int createDays = 0;
            for (BoBasicsRuleParam param : receiveRuleVo.getReceiveRule()) {
                if (param.getEnabled() && param.getType() == 6) {
                    releaseDays = param.getDays();
                }
                if (param.getEnabled() && param.getType() == 5) {
                    createDays = param.getDays();
                }
            }
            //遍历线索列表处理规则判断
            for (BoClueBase clueBase : clueBases) {
                BoClueOperateRecord boClueReleaseRecord = boClueOperateRecordService.getOne(
                        new LambdaQueryWrapper<BoClueOperateRecord>()
                                .eq(BoClueOperateRecord::getOperateType, NumberConstants.THREE)
                                .eq(BoClueOperateRecord::getClueId, clueBase.getClueId())
                                .orderByDesc(BoClueOperateRecord::getCreateTime)
                                .last("limit 1"));
                if (Objects.nonNull(boClueReleaseRecord)) {
                    // 检查线索创建人是否是领取人
                    if (Objects.equals(clueBase.getCreateBy(), user.getUserId())) {
                        // 检查是否在释放时间内
                        if (createDays > 0 && isWithinReleaseTime(boClueReleaseRecord.getCreateTime(), createDays)) {
                            throw new ServiceException(EdmErrorCode.RELEASE_CREATOR_IS_NOT_ALLOWED_TO_CLAIM, createDays);
                        }
                    }

                    // 检查线索原所属人是否是领取人
                    if (Objects.equals(boClueReleaseRecord.getOperateBy(), user.getUserId())) {
                        // 检查是否在释放时间内
                        if (releaseDays > 0 && isWithinReleaseTime(boClueReleaseRecord.getCreateTime(), releaseDays)) {
                            throw new ServiceException(EdmErrorCode.CLUE_ORIGINAL_OWNER_IS_NOT_ALLOWED_TO_CLAIM, releaseDays);
                        }
                    }
                }
            }
        }
        return clueBases;
    }

    /**
     * 商机线索所属人漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> getClueFunnelOwner(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        List<DownListVo> downListVos = baseMapper.relationFunnelOwner(reqDto, null);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(downListVos)) {
            for (DownListVo downListVo : downListVos) {
                if (downListVo.getId() == -2) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return downListVos;
    }

    /**
     * 商机线索分配人漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> getClueFunnelAllot(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        List<DownListVo> downListVos = baseMapper.relationFunnelAllot(reqDto, null);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(downListVos)) {
            for (DownListVo downListVo : downListVos) {
                if (downListVo.getId() == -2) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return downListVos;
    }

    /**
     * 商机线索创建人漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> getClueFunnelCreate(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        List<DownListVo> clueFunnelCreate = baseMapper.getClueFunnelCreate(reqDto);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(clueFunnelCreate)) {
            for (DownListVo downListVo : clueFunnelCreate) {
                if (downListVo.getId() == -2) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                } else if (Objects.equals(downListVo.getId(), CommonConstants.SYSTEM_BY)) {
                    downListVo.setValue(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, locale));
                }
            }
        }
        return clueFunnelCreate;
    }

    private void fillSystemCreateName(BoClueBaseVo clueBase) {
        if (!Objects.equals(clueBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            return;
        }
        clueBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, UserLocaleContextHolder.getLocale()));
    }

    /**
     * 商机线索线索来源漏斗
     *
     * @param reqDto 请求dto
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> getClueSourceType(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        List<DownListVo> result = new LinkedList<>();
        if (BoClueTypeEnum.PRIVATE_CLUE.getCode().equals(reqDto.getClueType())) {
            result = baseMapper.getClueSourceType(reqDto);
        }
        if (BoClueTypeEnum.OPEN_CLUE.getCode().equals(reqDto.getClueType())) {
            result = baseMapper.getClueSourceType(reqDto, BoClueTypeEnum.OPEN_CLUE.getCode());
        }
        if (CollUtil.isNotEmpty(result)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            for (DownListVo downListVo : result) {
                if (CharSequenceUtil.equals(downListVo.getValue(), NullDefaultConstants.NULL_STR)) {
                    downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return result;
    }

    /**
     * 检查给定的创建时间是否在指定天数范围内
     *
     * @param createTime 创建时间，用于计算与当前时间的时间差
     * @param days       指定的天数范围，判断创建时间是否在此范围内
     * @return 如果创建时间在指定天数范围内，则返回true；否则返回false
     */
    private boolean isWithinReleaseTime(Date createTime, int days) {
        // 获取当前时间
        Date now = new Date();
        // 计算当前时间与创建时间之间的天数差异
        long diffDays = DateUtil.between(createTime, now, DateUnit.DAY);
        // 判断时间差是否在指定天数范围内
        return diffDays <= days;
    }


    /**
     * 客户建档
     *
     * @param clueFilingVo 建档vo
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.ADD)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> customerFiling(BoClueFilingVo clueFilingVo) {
        BoClueBase boClueBase = baseMapper.selectById(clueFilingVo.getClueId());
        if (Objects.isNull(boClueBase)) {
            return BaseResult.ofFail(EdmErrorCode.CLUE_NOT_EXIST);
        }
        this.isDataPermissions(List.of(boClueBase.getClueId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        // 去掉判断，如果客户被删除，并不同步线索，所以此处去掉判断，建档后会将改客户id覆盖掉
        BaseResult<Object> insert = crmCustomerBaseService.insert(clueFilingVo);
        if (!insert.isSuccess()) {
            return BaseResult.ofFail(insert.errorCode());
        }
        CrmCustomerInsertRespVo respVo = (CrmCustomerInsertRespVo) insert.getData();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 更新线索关联的客户id
        BoClueBase updateBase = new BoClueBase();
        updateBase.setClueId(clueFilingVo.getClueId());
        updateBase.setCustomerId(respVo.getCustomerId());
        updateBase.setCustomerCode(respVo.getCustomerCode());
        updateBase.setUpdateBy(user.getUserId());
        updateBase.setOrgId(user.getOrgId());
        baseMapper.updateByPrimaryKeySelective(updateBase);
        // 保存操作日志
        clueOperateLogService.save(new BoClueOperateLog()
                .setClueId(clueFilingVo.getClueId())
                .setOperateType(BoClueOperateTypeEnum.FILE_CREATE.getCode())
                .setOperateBy(user.getUserId())
                .setOperateName(user.getRealName())
                .setOperateContent(BoClueOperateTypeEnum.FILE_CREATE.getContent())
                .setCreateTime(new Date())
                .setOrgId(user.getOrgId())
                .setTenantId(user.getTenantId()));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 联系人归档
     *
     * @param clueArchivesVo 联系人归档请求参数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> contactArchives(BoClueArchivesVo clueArchivesVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBase boClueBase = baseMapper.selectById(clueArchivesVo.getClueId());
        if (Objects.isNull(boClueBase)) {
            return BaseResult.ofFail(EdmErrorCode.CLUE_NOT_EXIST);
        }
        this.isDataPermissions(List.of(boClueBase.getClueId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        clueArchivesVo.setModuleId(boClueBase.getCustomerId());
        clueArchivesVo.setModuleName("Customer");
        clueArchivesVo.setCreateBy(user.getUserId());
        clueArchivesVo.setOrgId(user.getOrgId());
        clueArchivesVo.setTenantId(user.getTenantId());
        BaseResult<Object> baseResult = updateCustomerContact(clueArchivesVo.getClueId(), clueArchivesVo);
        if (!baseResult.isSuccess()) {
            return BaseResult.ofFail(baseResult.errorCode());
        }
        // 保存操作日志
        clueOperateLogService.save(new BoClueOperateLog()
                .setClueId(clueArchivesVo.getClueId())
                .setOperateType(BoClueOperateTypeEnum.FILE_ARCHIVE.getCode())
                .setOperateBy(user.getUserId())
                .setOperateName(user.getRealName())
                .setOperateContent(BoClueOperateTypeEnum.FILE_ARCHIVE.getContent())
                .setOrgId(user.getOrgId())
                .setTenantId(user.getTenantId())
                .setCreateTime(new Date()));
        return BaseResult.ofSuccess();
    }

    public void isDataPermissions(List<Long> clueIds, Integer userType, ErrorCodeModel errorContent) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BoClueBase> boClueBaseList = this.getBoClueInfoList(clueIds, null, user);
        if (CollectionUtils.isEmpty(boClueBaseList) || clueIds.size() != boClueBaseList.size()) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        // 权限校验
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        boClueBaseList.forEach(clueBase -> {
            if (!isRoleDataPermission(userType.equals(NumberConstants.INTEGER_ONE) ? clueBase.getCreateBy() :
                    clueBase.getOwnerBy(), authScope, user)) {
                throw new ServiceException(errorContent);
            }
        });
    }

    public static Boolean isRoleDataPermission(Long ownerBy, Set<Long> authScope, SecurityUserInfo user) {
        if (Objects.isNull(ownerBy)) {
            throw new ServiceException(EdmErrorCode.CLUE_CHECK_PERMISSION_NOT_EXIST);
        }
        // 权限校验
        authScope.add(user.getUserId());
        if (user.isOrgGeneralManager()) {
            authScope.add(NumberConstants.LONG_ZERO);
        }
        HashSet<Long> checkUserId = new HashSet<>();
        checkUserId.add(ownerBy);
        return CollUtil.containsAll(authScope, checkUserId)
                || CollUtil.contains(authScope, NumberConstants.LONG_ZERO);
    }

    /**
     * 获取当前用户是否在创建人/所属人数据范围
     *
     * @param clueRoleDataPermissionVo 校验vo
     * @return {@link Boolean }
     */
    public Boolean getRoleDataPermission(BoClueRoleDataPermissionVo clueRoleDataPermissionVo) {
        Long clueId = clueRoleDataPermissionVo.getClueId();
        BoClueBase boClueBase = baseMapper.selectById(clueId);
        if (Objects.isNull(boClueBase)) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        // 权限校验
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        authScope.add(user.getUserId());
        if (user.isOrgGeneralManager()) {
            authScope.add(NumberConstants.LONG_ZERO);
        }
        HashSet<Long> checkUserId = new HashSet<>();
        if (clueRoleDataPermissionVo.getUserType().equals(NumberConstants.INTEGER_ONE)) {
            checkUserId.add(boClueBase.getCreateBy());
        } else if (clueRoleDataPermissionVo.getUserType().equals(NumberConstants.INTEGER_TWO)) {
            checkUserId.add(boClueBase.getOwnerBy());
        }
        if (CollUtil.isEmpty(checkUserId)) {
            throw new ServiceException(EdmErrorCode.CLUE_CHECK_PERMISSION_NOT_EXIST);
        }
        return CollUtil.containsAll(authScope, checkUserId)
                || CollUtil.contains(authScope, NumberConstants.LONG_ZERO);
    }

    public BoClueBaseCountVo traceCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBasePageReqDto reqDto = new BoClueBasePageReqDto();
        reqDto.setOrgId(user.getOrgId());
        reqDto.setClueType(BoClueTypeEnum.PRIVATE_CLUE.getCode());
        BoClueBaseCountVo clueBaseCountVo = new BoClueBaseCountVo();
        Map<Integer, Object> countMap = baseMapper.traceCount(reqDto);
        if (CollUtil.isNotEmpty(countMap)) {
            Map<Integer, Long> newMap = countMap.entrySet().stream()
                    .filter(entry -> Objects.nonNull(entry.getValue()) && entry.getValue() instanceof Map)
                    .collect(Collectors.toMap(Map.Entry::getKey, entry -> (Long) ((Map<?, ?>) entry.getValue()).get("count")));
            clueBaseCountVo.setNotFollowUpCount(newMap.getOrDefault(BoClueTraceStatusEnum.TRACE_STATUS_ONE.getCode(), NumberConstants.LONG_ZERO));
            clueBaseCountVo.setFollowUpCount(newMap.getOrDefault(BoClueTraceStatusEnum.TRACE_STATUS_TWO.getCode(), NumberConstants.LONG_ZERO));
            clueBaseCountVo.setClosedCount(newMap.getOrDefault(BoClueTraceStatusEnum.TRACE_STATUS_THREE.getCode(), NumberConstants.LONG_ZERO));
            clueBaseCountVo.setAllCount(clueBaseCountVo.getNotFollowUpCount() + clueBaseCountVo.getFollowUpCount() + clueBaseCountVo.getClosedCount());
        }
        return clueBaseCountVo;
    }


    public List<BoClueBase> getBoClueInfoList(List<Long> clueIdList, Integer clueType, SecurityUserInfo user) {
        List<BoClueBase> clueIdsInfos = new ArrayList<>();
        if (CollUtil.isNotEmpty(clueIdList)) {
            clueIdsInfos = baseMapper
                    .selectList(new LambdaQueryWrapper<BoClueBase>()
                            .in(BoClueBase::getClueId, clueIdList)
                            .eq(!Objects.isNull(clueType), BoClueBase::getClueType, clueType)
                            .eq(BoClueBase::getOrgId, user.getOrgId()));
        }
        return clueIdsInfos;
    }

    public BaseResult<Object> updateCustomerContact(Long clueId, SysContactVo sysContactVo) {
        BaseResult<Object> insert = customerBaseTwoService.insertContact(sysContactVo);
        if (!insert.isSuccess()) {
            return BaseResult.ofFail(insert.errorCode());
        }
        SysContact contact = (SysContact) insert.getData();
        // 更新线索关联的联系人id
        SecurityUserInfo user = SecurityUtil.getUser();
        BoClueBase updateBase = new BoClueBase();
        updateBase.setClueId(clueId);
        updateBase.setContactId(contact.getContactId());
        updateBase.setUpdateBy(user.getUserId());
        updateBase.setOrgId(user.getOrgId());
        baseMapper.updateByPrimaryKeySelective(updateBase);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户线索分页查询
     *
     * @param reqDto 请求参数
     * @return {@link Page }<{@link BoClueBaseVo }>
     */
    public Page<BoClueBaseVo> customerPage(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqDto.setOrgId(user.getOrgId());
        if (Objects.nonNull(reqDto.getEndTime())) {
            reqDto.setEndTime(DateUtil.endOfDay(reqDto.getEndTime()));
        }
        handleCustomerStatusList(reqDto);
        Page<BoClueBaseVo> list = baseMapper.customerPage(new Page<>(reqDto.getPageNum(), reqDto.getPageSize()), reqDto);
        List<BoClueBaseVo> records = list.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> clueIds = records.stream().map(BoClueBaseVo::getClueId).toList();
            // 获取联系方式信息
            List<BoClueContactTypeValueVo> contactTypeValueVos = boClueContactTypeValueService.getlist(clueIds);
            Map<Long, List<BoClueContactTypeValueVo>> contactTypeValueMap = contactTypeValueVos.stream()
                    .collect(Collectors.groupingBy(BoClueContactTypeValueVo::getClueId));
            for (BoClueBaseVo clueBase : records) {
                // 设置跟进天数
                if (Objects.isNull(clueBase.getLastTraceTime())) {
                    clueBase.setFollowUpDays(DateUtil.between(beginOfDay(clueBase.getCreateTime()), beginOfDay(new Date()), DateUnit.DAY));
                } else {
                    clueBase.setFollowUpDays(DateUtil.between(beginOfDay(clueBase.getLastTraceTime()), beginOfDay(new Date()), DateUnit.DAY));
                }
                // 设置联系方式信息
                if (contactTypeValueMap.containsKey(clueBase.getClueId())) {
                    clueBase.setContactTypeList(contactTypeValueMap.get(clueBase.getClueId()));
                }
            }
        }
        return list;
    }

    /**
     * 客户线索所属人漏斗
     *
     * @param reqDto 请求参数
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> customerFunnelOwner(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        List<DownListVo> downListVos = baseMapper.customerFunnelOwner(reqDto);
        Locale locale = UserLocaleContextHolder.getLocale();
        downListVos.forEach(downListVo -> {
            if (downListVo.getId() == -2) {
                downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return downListVos;
    }

    /**
     * 客户线索来源漏斗
     *
     * @param reqDto 请求参数
     * @return {@link List }<{@link DownListVo }>
     */
    public List<DownListVo> customerFunnelSource(BoClueBasePageReqDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前组织
        reqDto.setOrgId(user.getOrgId());
        Locale locale = UserLocaleContextHolder.getLocale();
        List<DownListVo> downListVos = baseMapper.customerFunnelSource(reqDto);
        downListVos.forEach(downListVo -> {
            if (downListVo.getValue().equals(NullDefaultConstants.NULL_STR)) {
                downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return downListVos;
    }

    /**
     * 新增日程信息
     *
     * @param sysScheduleInfo 日程信息
     * @return {@link BaseResult }<{@link SysScheduleInfo }>
     */
    public BaseResult<SysScheduleInfo> addSysSchedule(SysScheduleInfo sysScheduleInfo) {
        if (!sysScheduleInfo.getBusinessType().equals(BizSourceBillTypeEnum.CLUE.getValue())) {
            throw new ServiceException(EdmErrorCode.INCORRECT_BUSINESS_TYPE_FOR_SCHEDULE_INFORMATION);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<SysScheduleInfo> insert = scheduleInfoService.insert(sysScheduleInfo, user);
        if (!insert.isSuccess()) {
            return insert;
        }
        this.isDataPermissions(List.of(sysScheduleInfo.getBusinessId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        BoClueBase updateClueBase = new BoClueBase();
        updateClueBase.setClueId(sysScheduleInfo.getBusinessId());
        updateClueBase.setUpdateBy(user.getUserId());
        updateClueBase.setOrgId(user.getOrgId());
        baseMapper.updateByPrimaryKeySelective(updateClueBase);
        return insert;
    }

    public BoClueBase setStageStatus(BoClueBase base, BoClueBaseVo baseInfo, BoClueBaseDto dto, SecurityUserInfo user) {
        if (!Objects.isNull(base.getStage()) && Objects.equals(BoClueStageEnum.STAGE_TYPE_SIX.getCode(), base.getStage())) {
            base.setStage(BoClueStageEnum.STAGE_TYPE_SIX.getCode());
            base.setTraceStatus(BoClueTraceStatusEnum.TRACE_STATUS_THREE.getCode());
            dto.setStage(BoClueStageEnum.STAGE_TYPE_SIX.getCode());
            dto.setTraceStatus(BoClueTraceStatusEnum.TRACE_STATUS_THREE.getCode());
        }
        if (Objects.isNull(base.getStage()) && !Objects.isNull(baseInfo)) {
            base.setStage(baseInfo.getStage());
            dto.setStage(baseInfo.getStage());
        }
        if (Objects.isNull(base.getTraceStatus()) && !Objects.isNull(baseInfo)) {
            base.setTraceStatus(baseInfo.getTraceStatus());
            dto.setTraceStatus(baseInfo.getTraceStatus());
        }
        base.setOrgId(user.getOrgId());
        return base;
    }

    public List<String> convertNullValue(List<String> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        return list.stream().map(o -> nullStr.equals(o) ? "" : o).toList();
    }

    public Boolean checkFilingCustomer(Long customerId, Long orgId) {
        if (Objects.isNull(customerId)) {
            return false;
        }
        Long normalCustomerCount = customerBaseTwoService.getNormalCustomerCount(customerId, orgId);
        return !normalCustomerCount.equals(NumberConstants.LONG_ZERO);
    }

    /**
     * 导出
     *
     * @param reqDto 导出数据查询参数
     * @return 是否成功
     */
    public BaseResult<Object> export(BoClueBasePageReqDto reqDto) {
        HttpServletResponse response = getResponse();
        SecurityUserInfo user = SecurityUtil.getUser();
        reqDto.setOrgId(user.getOrgId());
        if (Objects.nonNull(reqDto.getEndTime())) {
            reqDto.setEndTime(DateUtil.endOfDay(reqDto.getEndTime()));
        }
        handleCustomerStatusList(reqDto);
        List<BoClueBaseVo> list = baseMapper.selectPageList(reqDto);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        Map<String, String> contactMap = boClueContactTypeValueService.getlist(list.stream().map(BoClueBaseVo::getClueId).toList()).stream()
                .collect(Collectors.toMap(
                        vo -> vo.getClueId() + vo.getContactTypeCode(),
                        BoClueContactTypeValueVo::getValue,
                        (oldValue, newValue) -> newValue
                ));
        try {
            ExcelUtil.setMetaData(response);
            //内容策略
            WriteCellStyle headWriteCellStyle = new WriteCellStyle();
            WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
            //设置 水平居中
            contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
            org.springframework.core.io.Resource resource = new ClassPathResource("templates/BoClueBaseExportExcel.xlsx");
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .withTemplate(resource.getInputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, list.stream().map(x -> {
                BoClueBaseExportVo clueBase = new BoClueBaseExportVo();
                BeanUtils.copyProperties(x, clueBase);
                buildContact(x.getClueId(), contactMap, clueBase);
                clueBase.setPhone(replacePlus(clueBase.getPhone()));
                return clueBase;
            }).collect(Collectors.toList()));
            ExcelUtil.close(excelWriter, response);
            clueOperateLogService.insertLogImportExport(BeanUtil.copyToList(list, BoClueBase.class), BoClueOperateTypeEnum.EXPORT_NUMBER,
                    new Date(), user, NumberConstants.LONG_MINUS_ELEVEN);
        } catch (IOException e) {
            throw new ServiceException(e);
        }
        return BaseResult.ofSuccess(CommonErrorCode.EXPORTED_SUCCESSFULLY);
    }

    /**
     * 封装联系人联系方式
     *
     * @param clueId          联系方式对象
     * @param contactExportVo 导出数据对象
     */
    private void buildContact(Long clueId, Map<String, String> contactMap, BoClueBaseExportVo contactExportVo) {
        if (MapUtils.isNotEmpty(contactMap)) {
            contactExportVo.setAlibabaQianNiu(contactMap.get(clueId + ContactTypeCodeConstants.ALI_THOUSANDS_OF_COWS));
            contactExportVo.setFacebook(contactMap.get(clueId + ContactTypeCodeConstants.FACEBOOK));
            contactExportVo.setDingTalk(contactMap.get(clueId + ContactTypeCodeConstants.DING_TALK));
            contactExportVo.setDouYin(contactMap.get(clueId + ContactTypeCodeConstants.DOU_YIN));
            contactExportVo.setInstagram(contactMap.get(clueId + ContactTypeCodeConstants.INSTAGRAM));
            contactExportVo.setLinkedin(contactMap.get(clueId + ContactTypeCodeConstants.LINKEDIN));
            contactExportVo.setSkype(contactMap.get(clueId + ContactTypeCodeConstants.SKYPE));
            contactExportVo.setTikTok(contactMap.get(clueId + ContactTypeCodeConstants.TIK_TOK));
            contactExportVo.setTradeManager(contactMap.get(clueId + ContactTypeCodeConstants.TRADE_MANAGER));
            contactExportVo.setPinterest(contactMap.get(clueId + ContactTypeCodeConstants.PINTEREST));
            contactExportVo.setWechat(contactMap.get(clueId + ContactTypeCodeConstants.WECHAT));
            contactExportVo.setQq(contactMap.get(clueId + ContactTypeCodeConstants.QQ));
            contactExportVo.setWhatapps(contactMap.get(clueId + ContactTypeCodeConstants.WHATSAPP));
            contactExportVo.setTwitter(contactMap.get(clueId + ContactTypeCodeConstants.TWITTER));
            contactExportVo.setYouTobe(contactMap.get(clueId + ContactTypeCodeConstants.YOU_TOBE));
        }
    }

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> importBoClue(MultipartFile file) throws IOException {
        // 开启进度条任务
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();

        // 声明导入参数对象（sheet1）
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setClazz(BoClueBaseImportData.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setSheetNo(0);
        importVo.setFileName(file.getOriginalFilename());

        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());

        // 读取excel中的数据进对象
        List<BoClueBaseImportData> dataList = ExcelImportUtil.read(inputStream, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // boClue加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "boClue", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();

        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                try {
                    transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    doExcelImport(dataList, importProcess, irList, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProgressService.setProgress(importProcess);
                    dataSourceTransactionManager.commit(transactionStatus);
                } catch (ServiceException e) {
                    log.error("商机线索数据导入异常：{}", e.toString());
                    dataSourceTransactionManager.rollback(transactionStatus);
                    irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    // 设置错误文件
                    writeErrorExcel(user, file, importProcess, bos);
                } catch (Exception e) {
                    throw new ServiceException(e);
                } finally {
                    // 释放锁
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    private void doExcelImport(List<BoClueBaseImportData> dataList,
                               ImportProcess importProcess,
                               List<ImportValidatorResult> irList,
                               SecurityUserInfo user, Map<String, String> importMessageMap) {
        // set 实时滚动信息
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        importProcess.setProcessWithResult(5, irList);
        importProgressService.setProgress(importProcess);

        dataList.get(NumberConstants.ZERO).setUser(user);

        // 查询当前登陆人默认组织下的全部用户
        List<SysUser> allUserInfo = userQueryService.getSysUserByOrgId(user.getOrgId());
        // 用户信息转map key：姓名 val：用户id
        Map<String, SysUser> userMap = allUserInfo.stream()
                .filter(c -> StringUtils.isNotEmpty(c.getRealName()))
                .collect(Collectors.toMap(
                        SysUser::getRealName,
                        Function.identity(),
                        (existing, replacement) -> existing
                ));
        // 客户 默认组织下的全部客户
        Map<String, CrmCustomerBase> customerMap = getCrmCustomerList(user.getOrgId(), user.getTenantId(), null);
        // 获取所有的国家信息
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();

        // 获取所有的省份信息
        List<SysGeographicalProvince> provinces = sysGeographicalAreaService.getBaseMapper().selectAllProvince();
        // 将省份信息映射为以省份id为key的map，value为省份对象
        Map<Long, SysGeographicalProvince> provinceMap = provinces.stream()
                .collect(Collectors.toMap(SysGeographicalProvince::getId, Function.identity(), (k, v) -> k));

        // 获取所有的城市信息
        List<SysGeographicalArea> cities = sysGeographicalAreaService.getBaseMapper().selectAllCity();

        // 获取所有的大洲
        List<DownListVo> continents = sysGeographicalAreaService.getBaseMapper().continents();
        // 将大洲信息映射为以大洲id为key的map，value为大洲对象
        Map<Long, String> continentMap = continents.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));

        // 数据导入
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        importProcess.setProcessWithResult(10, irList);
        importProgressService.setProgress(importProcess);

        if (CollectionUtils.isNotEmpty(dataList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (BoClueBaseImportData boClueBase : dataList) {
                Long clueId = IdWorker.getId();
                boClueBase.setClueId(clueId);
                if (billIds.contains(clueId)) {
                    continue;
                }
                billIds.add(clueId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(clueId);
                billIdAndBillCodes.add(bill);
            }
            // 填充线索编码
            try {
                BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.BO_CLUE_BASE, BizSourceBillTypeEnum.CLUE,
                        user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                for (BoClueBaseImportData boClueBase : dataList) {
                    boClueBase.setClueCode(billCodeMap.get(boClueBase.getClueId()));
                }
            } catch (Exception e) {
                ImportValidatorResult validatorResult = ImportValidatorResult.error(ExceptionUtil.getRootCause(e).getMessage());
                validatorResult.setRowNumber(4);
                irList.add(validatorResult);
                throw new ServiceException(EdmErrorCode.FAILED_TO_IMPORT_BUSINESS_OPPORTUNITY_LEAD_DATA);
            }
        }

        // 校验数据集合
        verifyDataList(dataList, irList, importProcess, countries, cities, provinceMap, continentMap, userMap, importMessageMap);

        // 数据导入
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DATA_VALIDATED_COMPLETE_START_IMPORT), dataList.size()));
        importProcess.setProcessWithResult(65, irList);
        importProgressService.setProgress(importProcess);

        // 组装数据
        assemblyData(dataList, customerMap, user);

        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }


    private void verifyDataList(List<BoClueBaseImportData> dataList,
                                List<ImportValidatorResult> irList,
                                ImportProcess importProcess,
                                List<SysGeographicalCountry> countries,
                                List<SysGeographicalArea> cities,
                                Map<Long, SysGeographicalProvince> provinceMap,
                                Map<Long, String> continentMap,
                                Map<String, SysUser> userMap,
                                Map<String, String> importMessageMap) {
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));

        // key：编码:供货商名称:联系人名称 val：对象本身
        // 用于校验导入数据的唯一性
        importProcess.setProcessWithResult(15, irList);
        importProgressService.setProgress(importProcess);
        dataList.forEach(i -> {
            // 导入返回信息
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(i.getRowIndex());
            // 返回的错误信息集合
            List<ImportResult> results = new LinkedList<>();

            // 字段长度校验
            this.checkLength(i, results, importValidatorResult, importMessageMap);

            // 校验必填项字段
            validContact(i, userMap, results, importValidatorResult, importMessageMap);

            importProcess.setProcessWithResult(30, irList);
            importProgressService.setProgress(importProcess);

            // 国家，城市
            countryAndProvinceHelper(i, countries, cities, provinceMap, continentMap, results,
                    importValidatorResult, importMessageMap);

            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            importValidatorResult.setResults(results);
            irList.add(importValidatorResult);

            importProcess.setProcessWithResult(36, irList);
            importProgressService.setProgress(importProcess);
        });
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResults = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue()
                            && Objects.nonNull(i.getRowNumber())).toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResults.size()));
            importProcess.setProcessWithResult(50, irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(EdmErrorCode.FAILED_TO_IMPORT_BUSINESS_OPPORTUNITY_LEAD_DATA);
        }
    }

    /**
     * 校验长度
     */
    public void checkLength(BoClueBaseImportData i,
                            List<ImportResult> results,
                            ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) {
        validLength(i.getOwnerName(), "所属人", NumberConstants.FIFTY, results, importValidatorResult, importMessageMap);
        validLength(i.getClueContent(), "线索内容", NumberConstants.THREE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getStageName(), "线索阶段", NumberConstants.FOUR, results, importValidatorResult, importMessageMap);
        validLength(i.getTraceStatusName(), "跟进状态", NumberConstants.THREE, results, importValidatorResult, importMessageMap);
        validLength(i.getCustomerName(), "客户名称", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getContactName(), "联系人", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        // 国家
        validLength(i.getCountryName(), "国家", NumberConstants.FIFTY, results, importValidatorResult, importMessageMap);
        // 城市
        validLength(i.getCityName(), "城市", NumberConstants.FIFTY_FIVE, results, importValidatorResult, importMessageMap);
        validLength(i.getPhone(), "联系电话", NumberConstants.THIRTY, results, importValidatorResult, importMessageMap);
        validLength(i.getEmail(), "邮箱", NumberConstants.FIFTY_FIVE, results, importValidatorResult, importMessageMap);
        validLength(i.getWhatapps(), "WhatsApp", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getWechat(), "微信", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getDingTalk(), "钉钉", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getQq(), "QQ", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getSkype(), "Skype", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getAlibabaQianNiu(), "阿里千牛", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getDouYin(), "抖音", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getFacebook(), "Facebook", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getTikTok(), "Tik Tok", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getLinkedin(), "LinkedIn", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getTwitter(), "Twitter", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getPinterest(), "Pinterest", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getInstagram(), "Instagram", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
        validLength(i.getYouTobe(), "youtobe", NumberConstants.ONE_HUNDRED, results, importValidatorResult, importMessageMap);
    }

    /**
     * 长度校验
     *
     * @param value   参数值
     * @param colName 列名
     * @param length  长度
     */
    protected void validLength(String value, String colName, Integer length, List<ImportResult> results,
                               ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) { // 新增入参：importMessageMap
        if (colName.equals("线索内容") && CharSequenceUtil.isNotEmpty(value)
                && value.length() > length) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.FIELD_EXCEED_CHAR_LENGTH), colName, length));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        } else if (CharSequenceUtil.isNotEmpty(value)
                && value.length() > length) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.FIELD_WITH_VALUE_EXCEED_CHAR_LENGTH), colName, value, length));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
    }

    private void validContact(BoClueBaseImportData i, Map<String, SysUser> userMap,
                              List<ImportResult> results,
                              ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) { // 新增入参：importMessageMap
        if (ObjectUtil.isNotNull(i.getStageName())
                && ObjectUtil.isNull(getStageEnum(i.getStageName()))) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CLUE_STAGE_NOT_EXIST), i.getStageName()));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (ObjectUtil.isNotNull(i.getTraceStatusName()) &&
                ObjectUtil.isNull(getTraceStatusEnum(i.getTraceStatusName()))) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.TRACE_STATUS_NOT_EXIST), i.getTraceStatusName()));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (CharSequenceUtil.isBlank(i.getCustomerName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_NAME_NOT_FILLED)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (CharSequenceUtil.isBlank(i.getContactName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_NAME_NOT_FILLED)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (CharSequenceUtil.isNotBlank(i.getEmail()) && !isStrictValid(i.getEmail())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.EMAIL_FORMAT_INCORRECT), i.getEmail()));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (!(CharSequenceUtil.isNotBlank(i.getPhone()) || CharSequenceUtil.isNotBlank(i.getEmail()) ||
                (CharSequenceUtil.isNotBlank(i.getWhatapps()) || CharSequenceUtil.isNotBlank(i.getTradeManager()) ||
                        CharSequenceUtil.isNotBlank(i.getWechat()) || CharSequenceUtil.isNotBlank(i.getDingTalk()) ||
                        CharSequenceUtil.isNotBlank(i.getQq()) || CharSequenceUtil.isNotBlank(i.getSkype()) ||
                        CharSequenceUtil.isNotBlank(i.getAlibabaQianNiu()) || CharSequenceUtil.isNotBlank(i.getDouYin()) ||
                        CharSequenceUtil.isNotBlank(i.getFacebook()) || CharSequenceUtil.isNotBlank(i.getTikTok()) ||
                        CharSequenceUtil.isNotBlank(i.getLinkedin()) || CharSequenceUtil.isNotBlank(i.getTwitter()) ||
                        CharSequenceUtil.isNotBlank(i.getPinterest()) || CharSequenceUtil.isNotBlank(i.getInstagram()) ||
                        CharSequenceUtil.isNotBlank(i.getYouTobe())))) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_INFO_AT_LEAST_ONE_REQUIRED)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }

        SysUser sysUser;
        //所属人匹配id
        if (StringUtils.isNotEmpty(i.getOwnerName())) {
            sysUser = userMap.getOrDefault(i.getOwnerName(), null);
            if (ObjectUtil.isNotNull(sysUser)) {
                i.setOwnerBy(sysUser.getUserId());
            } else {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.OWNER_USER_NOT_EXIST), i.getOwnerName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void assemblyData(List<BoClueBaseImportData> dataList, Map<String, CrmCustomerBase> customerMap,
                             SecurityUserInfo user) {
        if (CollectionUtils.isEmpty(dataList)) {
            return;
        }
        Map<String, MAuxiliary> contactMap = auxiliaryService.getContactAuxMap();
        List<BoClueContactTypeValue> contactTypeList = new ArrayList<>();
        List<BoClueBase> clueBaseList = dataList.stream().map(data -> {
            BoClueBase base = new BoClueBase();
            BeanUtil.copyProperties(data, base);
            base.setDeleteFlag(NumberConstants.ZERO);
            base.setClueCode(data.getClueCode());
            base.setCustomerId(null);
            base.setCustomerCode(null);

            //客户名称匹配客户id
            if (MapUtils.isNotEmpty(customerMap)) {
                //客户名称匹配客户id
                CrmCustomerBase customerSysUser = customerMap.get(base.getCustomerName());
                base.setCustomerId(Objects.nonNull(customerSysUser) && Objects.nonNull(customerSysUser.getCustomerId()) ?
                        customerSysUser.getCustomerId() : null);
                base.setCustomerCode(Objects.nonNull(customerSysUser) && StringUtils.isNotEmpty(customerSysUser.getCustomerCode()) ?
                        customerSysUser.getCustomerCode() : null);
            }

            //线索阶段
            base.setStage(ObjectUtil.isNotNull(data.getStageName()) ? getStageEnum(data.getStageName()).getCode() :
                    BoClueStageEnum.STAGE_TYPE_ONE.getCode());
            //跟进状态
            base.setTraceStatus(ObjectUtil.isNotNull(data.getTraceStatusName()) ? getTraceStatusEnum(data.getTraceStatusName()).getCode() :
                    BoClueTraceStatusEnum.TRACE_STATUS_ONE.getCode());

            //未填写 所属人 则默认导入公海线索，如果填了所属人
            base.setClueType(StringUtils.isNotEmpty(data.getOwnerName()) ? BoClueTypeEnum.PRIVATE_CLUE.getCode() :
                    BoClueTypeEnum.OPEN_CLUE.getCode());

            base.setClueLevel(CustomerLevelEnum.THREE.getValue());
            base.setPrivateSource(BoCluePrivateSourceEnum.CREATE.getCode());
            base.setPrivateSourceTime(new Date());
            base.setCreateName(user.getRealName());
            base.setOrgId(user.getOrgId());
            base.setTenantId(user.getTenantId());
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
            base.setUpdateBy(user.getUserId());
            base.setCreateTime(new Date());
            base.setUpdateTime(base.getCreateTime());
            this.setContactTypeValue(data, contactTypeList, contactMap, user);
            return base;
        }).collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(clueBaseList)) {
            baseMapper.batchInsert(clueBaseList);
            clueOperateLogService.insertLogImportExport(clueBaseList, BoClueOperateTypeEnum.IMPORT_NUMBER,
                    new Date(), user, NumberConstants.LONG_MINUS_TEN);
        }
        // 保存联系人信息
        if (CollectionUtils.isNotEmpty(contactTypeList)) {
            boClueContactTypeValueService.getBaseMapper().insertBatch(contactTypeList);
        }
    }

    private void countryAndProvinceHelper(BoClueBaseImportData data,
                                          List<SysGeographicalCountry> countries,
                                          List<SysGeographicalArea> cities,
                                          Map<Long, SysGeographicalProvince> provinceMap,
                                          Map<Long, String> continentMap,
                                          List<ImportResult> results,
                                          ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCountryName())) {
            Optional<SysGeographicalCountry> firstCountry = countries.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getCname())
                            && i.getCname().startsWith(data.getCountryName())).findFirst();
            // 如果找到了匹配的国家对象
            if (firstCountry.isPresent()) {
                SysGeographicalCountry country = firstCountry.get();
                // 设置data的countryId为匹配的国家id
                data.setCountryId(Math.toIntExact(country.getId()));
                // 设置data的countryName为匹配的国家名
                data.setCountryName(country.getCname());
                // 设置data的region为匹配的国家所属的大洲id
                try {
                    Integer continentId = country.getContinentId();
                    data.setRegionId(continentId);
                    data.setRegionName(continentMap.get(Long.valueOf(continentId)));
                } catch (Exception e) {
                    log.info("The country does not match the continent id：{}", country.getContinentId());
                }
            } else {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.COUNTRY_NOT_EXIST), data.getCountryName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        }
        if (CharSequenceUtil.isNotBlank(data.getCityName())) {
            // 从城市信息中找到地区名为data.getRebeeRegionName()的城市对象
            Optional<SysGeographicalArea> firstCity = cities.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getCname())
                            && i.getCname().startsWith(data.getCityName())).findFirst();
            // 如果找到了匹配的城市对象
            if (firstCity.isPresent()) {
                SysGeographicalArea city = firstCity.get();
                // 设置data的cityId为匹配的城市id
                data.setCityId(Math.toIntExact(city.getId()));
                // 设置data的cityName为匹配的城市名
                data.setCityName(city.getCname());
                // 设置data的provinceId为匹配的城市所属的省份id
                data.setProvinceId(Math.toIntExact(city.getStateId()));
                // 获取匹配的城市所属的省份对象
                SysGeographicalProvince province1 = provinceMap.get(city.getStateId());
                if (ObjectUtil.isNotNull(province1)) {
                    // 设置data的provinceName为匹配的省份名
                    data.setProvinceName(province1.getCname());
                }
            } else {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CITY_NOT_EXIST), data.getCityName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        }
    }

    private void setContactTypeValue(BoClueBaseImportData base,
                                     List<BoClueContactTypeValue> contactTypeList, Map<String, MAuxiliary> contactMap, SecurityUserInfo user) {
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.ALI_THOUSANDS_OF_COWS, base.getAlibabaQianNiu(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.FACEBOOK, base.getFacebook(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.DING_TALK, base.getDingTalk(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.DOU_YIN, base.getDouYin(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.INSTAGRAM, base.getInstagram(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.LINKEDIN, base.getLinkedin(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.SKYPE, base.getSkype(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.TIK_TOK, base.getTikTok(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.TRADE_MANAGER, base.getTradeManager(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.PINTEREST, base.getPinterest(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.WECHAT, base.getWechat(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.QQ, base.getQq(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.WHATSAPP, base.getWhatapps(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.TWITTER, base.getTwitter(), user);
        setContactTypeValue(base.getClueId(), contactTypeList, contactMap, ContactTypeCodeConstants.YOU_TOBE, base.getYouTobe(), user);
    }

    private void setContactTypeValue(Long clueId, List<BoClueContactTypeValue> contactTypeList, Map<String, MAuxiliary> contactMap, String key, String var, SecurityUserInfo user) {
        BoClueContactTypeValue obj = new BoClueContactTypeValue();
        Date now = new Date();
        if (ObjectUtil.isNotNull(var) && (MapUtils.isNotEmpty(contactMap))) {
            MAuxiliary mAuxiliary = contactMap.get(key);
            if (ObjectUtil.isNotNull(mAuxiliary)) {
                obj.setId(IdWorker.getId());
                obj.setClueId(clueId);
                obj.setContactTypeCode(mAuxiliary.getContactTypeCode());
                obj.setAuxId(mAuxiliary.getId());
                obj.setAuxName(mAuxiliary.getCnName());
                obj.setValue(var);
                obj.setCreateBy(user.getUserId());
                obj.setUpdateBy(user.getUserId());
                obj.setCreateTime(now);
                obj.setUpdateTime(now);
                obj.setOrgId(user.getOrgId());
                obj.setTenantId(user.getTenantId());
                contactTypeList.add(obj);
            }
        }
    }

    private void writeErrorExcel(SecurityUserInfo user, MultipartFile file,
                                 ImportProcess importProcess,
                                 ByteArrayOutputStream bos) {
        if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                && ImportResult.containErrorResult(r.getResults()))) {
            importProcess.setIsNeedErrorFile(Boolean.TRUE);
            importProcess.setErrorExcelFileName(file.getOriginalFilename());
            importProcess.setHeadRowIndex(2);
            try {
                excelExportUtil.writeErrorExcel1(25, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                importProcess.setProgress(75.0);
                importProgressService.setProgress(importProcess);
            } catch (IOException ex) {
                throw new ServiceException(ex);
            }
        }
    }

    private void setCustomer(Long orgId, BoClueBase base) {
        base.setCustomerId(null);
        base.setCustomerCode(null);
        if (StringUtils.isNotEmpty(base.getCustomerName())) {
            CustomerOrderExternalReqVo externalReqVo = new CustomerOrderExternalReqVo();
            externalReqVo.setCustomerStatusLsit(List.of(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()));
            externalReqVo.setOrgId(orgId);
            externalReqVo.setRecycleType(RecycleTypeEnum.NORMAL.getType());
            externalReqVo.setCustomerName(base.getCustomerName());
            List<CustomerOrderExternalRespVo> result = crmCustomerBaseService.getBaseMapper().externalCustomerPage(externalReqVo);
            if (CollectionUtils.isNotEmpty(result)) {
                CustomerOrderExternalRespVo customer = result.get(NumberConstants.ZERO);
                //客户名称匹配客户id
                base.setCustomerId(Objects.nonNull(customer) && Objects.nonNull(customer.getCustomerId()) ?
                        customer.getCustomerId() : null);
                base.setCustomerCode(Objects.nonNull(customer) && StringUtils.isNotEmpty(customer.getCustomerCode()) ?
                        customer.getCustomerCode() : null);
                OriginalCustomerIdUtil.setOriginalCustomerId(base, BoClueBase::getOriginalCustomerId,
                        BoClueBase::getCustomerId, BoClueBase::setOriginalCustomerId);
            }
        }
    }

    private Map<String, CrmCustomerBase> getCrmCustomerList(Long orgId, Long tenantId,
                                                            List<String> crmCustomerName) {
        // 客户 默认组织下的全部客户
        List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.getBaseMapper().selectCrmListByCustomerName(crmCustomerName,
                RecycleTypeEnum.NORMAL.getType(), List.of(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()), tenantId, orgId);
        // 客户信息转map key：姓名 val：用户id
        Map<String, CrmCustomerBase> crmCustomerMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(crmCustomerBases)) {
            crmCustomerMap = new HashMap<>(crmCustomerBases.size());
            for (CrmCustomerBase customerBase : crmCustomerBases) {
                if (Objects.nonNull(customerBase) && StringUtils.isNotEmpty(customerBase.getCustomerName())) {
                    crmCustomerMap.put(customerBase.getCustomerName(), customerBase);
                }
            }
        }
        return crmCustomerMap;
    }

    public String dataMark(String data) {
        if (StrUtil.isEmpty(data)) {
            return null;
        }
        if (data.length() == 1) {
            return data + "******";
        }
        return data.substring(0, 1) + "******" + data.substring(data.length() - 1, data.length());
    }
}
