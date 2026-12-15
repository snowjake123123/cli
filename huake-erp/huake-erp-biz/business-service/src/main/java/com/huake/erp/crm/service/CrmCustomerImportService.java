package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.metadata.CellExtra;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.common.handler.MybatisEditRecordTableNameHandler;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.ExcelMergeListener;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.FollowedUpCustomerEnum;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerContactSelfImportVo;
import com.huake.erp.crm.vo.req.CrmCustomerSelfImportVo;
import com.huake.erp.crm.vo.req.CrmOpenSelfImportVo;
import com.huake.erp.crm.vo.req.CrmPrivateSelfImportVo;
import com.huake.erp.crm.vo.req.CrmStorageCapacityCountVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseImportVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.crm.vo.resp.CrmStorageCapacityCountRespVo;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.MAuxiliaryService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysEditRecordService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.huake.erp.crm.enums.CustomerDealStatusEnum.DEAL_STATUS_EXPLAIN_LIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_BUSINESS_TYPE_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CITY_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CONTACT_EMAIL_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CONTACT_GENDER_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CONTACT_PRIMARY_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_COUNTRY_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CREATE_TIME_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CREATOR_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_DEPT_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_FOCUS_PRODUCT_LIMIT;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_LEVEL_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_NAME_EMPTY;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_PROVINCE_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_SOURCE_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_STATUS_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_TYPE_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.DATE_ESTABLISH_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_TEMPLATE_ERROR;
/**
 * 期初客户数据导入处理业务
 *
 * @author kimi
 * @since 2023-12-27
 */
@Service
@Slf4j
public class CrmCustomerImportService {
    @Resource
    private CrmCustomerBaseService baseService;
    @Resource
    private CrmCustomerImportService selfService;
    @Resource
    private CrmCustomerDetailService detailService;
    @Resource
    private CrmChargeUserService chargeUserService;
    @Resource
    private CrmStorageCapacityService storageCapacityService;
    @Resource
    private SysContactService contactService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmOperationRecordService crmOperationRecordService;
    @Resource
    private BizImportBatchService importBatchService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private CrmOpenPoolService openPoolService;
    @Resource
    private BatchGetCodeService batchGetCodeService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private SysEditRecordService sysEditRecordService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmOpenPoolDeptRelationService crmOpenPoolDeptRelationService;
    @Resource
    private MAuxiliaryService mAuxiliaryService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private CrmCustomerWebsiteCleanService crmCustomerWebsiteCleanService;

    private static final String[] DATE_FORMAT = new String[]{"yyyy-MM-dd", "yyyy/MM/dd", "yyyy年MM月dd日", "yyyyMMdd",
            "yyyy-MM-dd HH:mm:ss", "yyyy/MM/dd HH:mm:ss", "yyyy年MM月dd日 HH时mm分ss秒", "yyyyMMddHHmmss"};
    private static final Pattern DEFAULT_EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$");
    /**
     * 私海导入模板的错误信息列（模板共 35 列）
     */
    private static final int PRIVATE_ERROR_COLUMN = 35;
    /**
     * 公海导入模板的错误信息列（模板共 36 列）
     */
    private static final int OPEN_ERROR_COLUMN = 36;
    /**
     * 客户备注写入长度上限，不超过网页编辑客户时的备注长度校验（1028）
     */
    private static final int REMARKS_MAX_LENGTH = 1000;
    /**
     * 公司简介写入长度上限，不超过网页编辑客户时的公司简介长度校验（1028）
     */
    private static final int COMPANY_PROFILE_MAX_LENGTH = 1000;
    /**
     * 客户档案没有英文名称字段，导入的英文名以此前缀写进公司简介
     */
    private static final String EN_NAME_PREFIX = "英文名：";
    /**
     * 未填写关注产品时的默认值（10 个空位）
     */
    private static final String EMPTY_FOCUS_PRODUCT = ",,,,,,,,,";

    private static void crmSource(Map<String, SysAuxiliaryPageVo> crmSource, CrmCustomerSelfImportVo data,
                                  List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(data.getCustomerSourceName())) {
            return;
        }
        SysAuxiliaryPageVo source = crmSource.get(data.getCustomerSourceName());
        if (Objects.isNull(source)) {
            results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_SOURCE_NOT_EXIST), data.getCustomerSourceName()));
        } else {
            data.setCustomerSource(source.getId());
            data.setCustomerSourceName(source.getSourceName() + StrPool.DASHED + source.getSourceWay());
        }
    }

    private static void crmCreator(SecurityUserInfo user, Map<String, Long> userMap, CrmCustomerSelfImportVo data,
                                   List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCreateName())) {
            if (userMap.containsKey(data.getCreateName())) {
                Long userId = userMap.get(data.getCreateName());
                data.setCreateBy(userId);
            } else {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CREATOR_NOT_EXIST), data.getCreateName()));
                data.setCreateBy(user.getUserId());
                data.setCreateName(user.getRealName());
            }
        } else {
            data.setCreateBy(user.getUserId());
            data.setCreateName(user.getRealName());
        }
    }

    private static void crmType(Map<String, String> customerTypeMap, CrmCustomerSelfImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(data.getCustomerTypeName())) {
            return;
        }
        String customerType = customerTypeMap.get(data.getCustomerTypeName());
        if (CharSequenceUtil.isBlank(customerType)) {
            switch (data.getCustomerTypeName()) {
                case "小型" -> data.setCustomerType(customerTypeMap.get("小型公司"));
                case "中型" -> data.setCustomerType(customerTypeMap.get("中型公司"));
                case "大型" -> data.setCustomerType(customerTypeMap.get("大型公司"));
                default ->
                        results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_TYPE_NOT_EXIST), data.getCustomerTypeName()));
            }
        } else {
            data.setCustomerType(customerType);
        }
    }

    private static void buildContactTypeFiled(SysContact sysContact, Map<String, MAuxiliary> auxiliaryMap,
                                              String code, String c, List<ContactTypeFiledValue> filedValueList) {
        ContactTypeFiledValue filedValue = new ContactTypeFiledValue();
        filedValue.setTenantId(sysContact.getTenantId());
        filedValue.setOrgId(sysContact.getOrgId());
        filedValue.setContactId(sysContact.getContactId());
        filedValue.setAuxId(auxiliaryMap.get(code).getId());
        filedValue.setAuxName(auxiliaryMap.get(code).getCnName());
        filedValue.setModuleName(ModuleConstants.CUSTOMER);
        filedValue.setValue(c);
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(code)) {
            filedValue.setCleanValue(SysContactService.cleanContactPhone(c));
        }
        filedValue.setContactTypeCode(code);
        filedValueList.add(filedValue);
    }

    private static ContactTypeFiledValue buildContactTypeFiled(SysContactVo sysContact, Map<String, MAuxiliary> auxiliaryMap,
                                                               String typeCode, String value) {
        ContactTypeFiledValue filedValue = new ContactTypeFiledValue();
        filedValue.setTenantId(sysContact.getTenantId());
        filedValue.setOrgId(sysContact.getOrgId());
        filedValue.setContactId(sysContact.getContactId());
        filedValue.setAuxId(auxiliaryMap.get(typeCode).getId());
        filedValue.setAuxName(auxiliaryMap.get(typeCode).getCnName());
        filedValue.setModuleName(ModuleConstants.CUSTOMER);
        filedValue.setValue(value);
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(typeCode)) {
            filedValue.setCleanValue(SysContactService.cleanContactPhone(value));
        }
        filedValue.setContactTypeCode(typeCode);
        filedValue.setId(IdWorker.getId());
        return filedValue;
    }

    private static void createTimeAndContactTime(CrmCustomerSelfImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCreateTimeStr())) {
            try {
                data.setCreateTime(DateUtil.parse(data.getCreateTimeStr(), DATE_FORMAT));
            } catch (Exception e) {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CREATE_TIME_FORMAT_ERROR)));
            }
        } else {
            data.setCreateTime(new Date());
        }
    }

    private static List<CrmCustomerBase> buildBase(List<CrmCustomerSelfImportVo> handlerDataList, CustomerStatusEnum customerStatusEnum, SecurityUserInfo user) {
        return handlerDataList.stream().map(h -> {
            CrmCustomerBase base = new CrmCustomerBase();
            BeanUtil.copyProperties(h, base);
            // 客户基本信息字段
            base.setCustomerStatus(customerStatusEnum.getValue());
            if (CharSequenceUtil.isBlank(base.getCustomerShortName())) {
                base.setCustomerShortName("");
            }
            base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            base.setSource(BizOrderSourceEnum.IMPORT.getValue());
            base.setRecycleType(0);
            base.setOrgId(user.getOrgId());
            base.setTenantId(user.getTenantId());
            base.setUpdateBy(user.getUserId());
            base.setUpdateTime(new Date());
            return base;
        }).toList();
    }

    @NotNull
    private static List<CrmCustomerDetail> getCrmCustomerDetails(Long userId, Long tenantId, List<CrmCustomerSelfImportVo> handlerDataList) {
        return handlerDataList.stream().map(d -> {
            CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
            BeanUtil.copyProperties(d, crmCustomerDetail);
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getBusinessAddress())
                    && crmCustomerDetail.getBusinessAddress().length() > 500) {
                crmCustomerDetail.setBusinessAddress(crmCustomerDetail.getBusinessAddress().substring(0, 500));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getTelephone())
                    && crmCustomerDetail.getTelephone().length() > 200) {
                crmCustomerDetail.setTelephone(crmCustomerDetail.getTelephone().substring(0, 200));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getWebsite())
                    && crmCustomerDetail.getWebsite().length() > 100) {
                crmCustomerDetail.setWebsite(crmCustomerDetail.getWebsite().substring(0, 100));
            }
            crmCustomerDetail.setRemarks(ImportText.append(null, crmCustomerDetail.getRemarks(), REMARKS_MAX_LENGTH));
            crmCustomerDetail.setCompanyProfile(ImportText.append(null, enNameProfile(d.getCustomerEnName()), COMPANY_PROFILE_MAX_LENGTH));
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getPostCode())
                    && crmCustomerDetail.getPostCode().length() > 10) {
                crmCustomerDetail.setPostCode(crmCustomerDetail.getPostCode().substring(0, 10));
            }
            crmCustomerDetail.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            crmCustomerDetail.setDetailId(IdWorker.getId());
            crmCustomerDetail.setTenantId(tenantId);
            crmCustomerDetail.setUpdateBy(userId);
            crmCustomerDetail.setUpdateTime(new Date());
            return crmCustomerDetail;
        }).toList();
    }

    public void insertContactHandler(List<CrmCustomerSelfImportVo> handlerDataList, SecurityUserInfo user) {
        List<ContactTypeFiledValue> filedValueList = new ArrayList<>();
        List<SysContact> contactList = new ArrayList<>();
        Map<String, MAuxiliary> auxiliaryMap = auxiliaryService.getContactAuxCodeMap();
        for (CrmCustomerSelfImportVo crmCustomerSelfImportVo : handlerDataList) {
            for (CrmCustomerContactSelfImportVo c : crmCustomerSelfImportVo.getContactImportVos()) {
                SysContact sysContact = new SysContact();
                BeanUtil.copyProperties(c, sysContact);
                sysContact.setContactId(IdWorker.getId());
                sysContact.setModuleId(crmCustomerSelfImportVo.getCustomerId());
                sysContact.setOrgId(user.getOrgId());
                sysContact.setTenantId(user.getTenantId());
                sysContact.setModuleName(ModuleConstants.CUSTOMER);
                sysContact.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                sysContact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
                sysContact.setCreateTime(crmCustomerSelfImportVo.getCreateTime());
                sysContact.setCreateBy(crmCustomerSelfImportVo.getCreateBy());
                sysContact.setUpdateBy(crmCustomerSelfImportVo.getCreateBy());
                sysContact.setUpdateTime(crmCustomerSelfImportVo.getCreateTime());
                //电话
                if (CharSequenceUtil.isNotBlank(c.getPhone())) {
                    buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.LANDLINE_PHONE,
                            c.getPhone(), filedValueList);
                }
                //手机
                if (CharSequenceUtil.isNotBlank(c.getCellphone())) {
                    buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.PHONE,
                            c.getCellphone(), filedValueList);
                }
                // 联系邮箱
                if (CharSequenceUtil.isNotBlank(c.getCommonMail())) {
                    sysContact.setEnableCommonMerge(true);
                    sysContact.setCommonUpdateTime(new Date());
                }
                // 备用邮箱
                if (CharSequenceUtil.isNotBlank(c.getAlternativeMail())) {
                    sysContact.setEnableAlternativeMerge(true);
                    sysContact.setAlternativeUpdateTime(new Date());
                }
                contactList.add(sysContact);
            }
        }
        if (CollUtil.isNotEmpty(contactList)) {
            contactService.getBaseMapper().insertBatch(contactList);
        }
        if (CollUtil.isNotEmpty(filedValueList)) {
            contactTypeFiledValueService.getBaseMapper().insertBatch(filedValueList);
        }
    }

    private static void establishDate(CrmCustomerSelfImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(data.getEstablishDateStr())) {
            return;
        }
        try {
            data.setEstablishDate(DateUtil.parse(data.getEstablishDateStr(), DATE_FORMAT));
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(DATE_ESTABLISH_FORMAT_ERROR)));
        }
    }

    private static void dealStatus(boolean existsInDb, CrmCustomerSelfImportVo
            crmCustomerSelfImportVo, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(crmCustomerSelfImportVo.getDealStatusText())) {
            if (DEAL_STATUS_EXPLAIN_LIST.contains(crmCustomerSelfImportVo.getDealStatusText())) {
                crmCustomerSelfImportVo.setDealStatus(CustomerDealStatusEnum.getDealStatusEnumByExplain(crmCustomerSelfImportVo.getDealStatusText()));
            } else {
                crmCustomerSelfImportVo.setDealStatus(CustomerDealStatusEnum.UNSETTLED.getDealStatus());
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_STATUS_NOT_EXIST), crmCustomerSelfImportVo.getDealStatusText()));
            }
        } else {
            if (!existsInDb) {
                crmCustomerSelfImportVo.setDealStatus(CustomerDealStatusEnum.UNSETTLED.getDealStatus());
            }
        }
    }

    /**
     * 私海客户档案导入
     *
     * @param file 文件
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @SneakyThrows
    public BaseResult<Object> importPrivateCustomer(MultipartFile file) {
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(CrmPrivateSelfImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        // 读取excel数据
        ExcelMergeListener<CrmPrivateSelfImportVo> readListener = ExcelImportUtil.readListener(inputStream, importVo);
        importProcess.setProcessWithResult(5, new ArrayList<>());
        // 加锁
        SecurityUserInfo user = SecurityUtil.getUser();
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "crm", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    selfService.doImportPrivateCustomer(readListener, importVo, importProcess, irList, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (Exception e) {
                    importFailed(e, status, importProcess, irList, file.getOriginalFilename(), bos.toByteArray(),
                            PRIVATE_ERROR_COLUMN, user, locale);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    log.info("客户档案导入完成");
                    HuakeSecurityContextHolder.clearContext();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 公海客户档案导入
     *
     * @param file 文件
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @SneakyThrows
    public BaseResult<Object> importOpenCustomer(MultipartFile file) {
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(CrmOpenSelfImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        // 读取excel数据
        ExcelMergeListener<CrmOpenSelfImportVo> readListener = ExcelImportUtil.readListener(inputStream, importVo);
        importProcess.setProcessWithResult(5, new ArrayList<>());
        // 加锁
        SecurityUserInfo user = SecurityUtil.getUser();
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "crm", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    selfService.doImportOpenCustomer(readListener, importVo, importProcess, irList, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (Exception e) {
                    importFailed(e, status, importProcess, irList, file.getOriginalFilename(), bos.toByteArray(),
                            OPEN_ERROR_COLUMN, user, locale);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    log.info("公海客户导入删除redis锁数据{}", processKey);
                    importProgressService.endProgress(importProcess);
                    HuakeSecurityContextHolder.clearContext();
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 客户导入失败：回滚，并保证导入结果里有失败原因；有行级错误时生成错误文件
     *
     * @param e             异常
     * @param status        导入事务
     * @param importProcess 导入进度
     * @param irList        导入结果
     * @param fileName      上传的文件名
     * @param content       上传的文件内容
     * @param errorColumn   错误信息写入的列
     * @param user          导入人
     * @param locale        导入人的语言
     */
    void importFailed(Exception e, TransactionStatus status, ImportProcess importProcess, List<ImportValidatorResult> irList,
                      String fileName, byte[] content, int errorColumn, SecurityUserInfo user, Locale locale) {
        log.error("客户档案导入异常", e);
        transactionManager.rollback(status);
        // 校验不通过时结果里已有错误；其余异常（如写库失败）补一条通用失败提示，避免界面只显示失败没有原因
        if (!ImportValidatorResult.containErrorResult(irList)) {
            irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(CommonErrorCode.IMPORT_FAILED, locale)));
        }
        importProcess.setImportResultList(irList);
        importProgressService.setProgress(importProcess);
        if (irList.stream().noneMatch(r -> Objects.nonNull(r.getRowNumber()) && ImportResult.containErrorResult(r.getResults()))) {
            return;
        }
        importProcess.setIsNeedErrorFile(Boolean.TRUE);
        importProcess.setErrorExcelFileName(fileName);
        importProcess.setHeadRowIndex(2);
        importProgressService.setProgress(importProcess);
        try {
            excelExportUtil.writeErrorExcel1(errorColumn, importProcess, content, user.getTenantId(), user.getOrgId());
            importProcess.setProgress(75.0);
            importProgressService.setProgress(importProcess);
        } catch (IOException ex) {
            log.error("导出错误文件失败", ex);
        }
    }

    private <T> void checkRequired(ExcelMergeListener<T> readListener, List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        List<T> dataList = readListener.getDataList();
        if (CollUtil.isEmpty(dataList)) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(IMPORT_TEMPLATE_ERROR));
            irList.add(result);
            return;
        }
        List<CellExtra> extraMergeInfoList = readListener.getExtraMergeInfoList();
        // 获取合并行中除了第一行其他行的行号
        Set<Integer> mergeRowIndexs = new HashSet<>();
        if (CollUtil.isNotEmpty(extraMergeInfoList)) {
            for (CellExtra cellExtra : extraMergeInfoList) {
                for (int i = cellExtra.getFirstRowIndex() + 1; i <= cellExtra.getLastRowIndex(); i++) {
                    mergeRowIndexs.add(i);
                }
            }
        }
        for (T t : dataList) {
            Integer rowIndex = BeanUtil.getProperty(t, "rowIndex");
            Integer dataIndex = rowIndex - 1;
            if (mergeRowIndexs.contains(dataIndex)) {
                continue;
            }
            Object customerName = BeanUtil.getProperty(t, "customerName");
            if (StrUtil.isBlankIfStr(customerName)) {
                ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(CUSTOMER_NAME_EMPTY), rowIndex);
                result.setRowNumber(rowIndex);
                irList.add(result);
            }
        }
    }

    private void businessType(Map<String, Long> businessTypeMap, CrmCustomerSelfImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(data.getBusinessTypeName())) {
            return;
        }
        Long businessType = businessTypeMap.get(data.getBusinessTypeName());
        if (Objects.isNull(businessType)) {
            results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_BUSINESS_TYPE_NOT_EXIST), data.getBusinessTypeName()));
        } else {
            data.setBusinessType(businessType);
        }
    }

    private void contactCheck(CrmCustomerSelfImportVo crmCustomerSelfImportVo, Map<String, String> sexMap,
                              List<ImportResult> results, Map<String, String> importMessageMap) {
        if (checkCustomerContactIsNull(crmCustomerSelfImportVo)) {
            return;
        }
        // 转换联系人
        List<CrmCustomerContactSelfImportVo> contacts = new ArrayList<>();
        CrmCustomerContactSelfImportVo contactSelfImportVo = new CrmCustomerContactSelfImportVo();
        BeanUtil.copyProperties(crmCustomerSelfImportVo, contactSelfImportVo, "remarks");
        contactSelfImportVo.setRemarks(crmCustomerSelfImportVo.getContactRemarks());
        // 性别
        String sexName = contactSelfImportVo.getSexName();
        if (CharSequenceUtil.isNotBlank(sexName)) {
            if (sexMap.containsKey(sexName)) {
                contactSelfImportVo.setSex(sexMap.get(sexName));
            } else {
                contactSelfImportVo.setSex(sexMap.get("未知"));
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CONTACT_GENDER_NOT_EXIST), sexName));
            }
        } else {
            contactSelfImportVo.setSex(sexMap.get("未知"));
        }
        // 是否默认联系人
        String isDefaultName = contactSelfImportVo.getIsDefaultName();
        if (CharSequenceUtil.isBlank(isDefaultName)) {
            contactSelfImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
        } else {
            if (isDefaultName.equals("是") || isDefaultName.equals("否")) {
                contactSelfImportVo.setIsDefault(isDefaultName.equals("是") ? DefaultStatusEnum.THE_DEFAULT.getKey() : DefaultStatusEnum.NOT_DEFAULT.getKey());
            } else {
                contactSelfImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CONTACT_PRIMARY_NOT_EXIST), isDefaultName));
            }
        }
        contacts.add(contactSelfImportVo);
        // 处理联系人备用邮箱
        String commonMail = contactSelfImportVo.getCommonMail();
        String alternativeMailStr = contactSelfImportVo.getAlternativeMail();
        if (CharSequenceUtil.isNotEmpty(alternativeMailStr)) {
            String replace = alternativeMailStr.replace("，", ",");
            String[] alternativeMailArray = replace.split(",");
            Set<String> alternativeMailSet = new HashSet<>();
            for (int i = 0; i < alternativeMailArray.length; i++) {
                String alternativeMail = alternativeMailArray[i];
                if (CharSequenceUtil.isNotBlank(alternativeMail)) {
                    // 判断重复
                    if (CharSequenceUtil.isNotBlank(commonMail) && CharSequenceUtil.equals(alternativeMail, commonMail)) {
                        continue;
                    }
                    if (alternativeMailSet.contains(alternativeMail)) {
                        continue;
                    }
                    alternativeMailSet.add(alternativeMail);
                    ImportResult alternativeMailResult = validEmail(alternativeMail, importMessageMap);
                    if (Objects.nonNull(alternativeMailResult)) {
                        results.add(alternativeMailResult);
                    }
                    if (i == 0) {
                        contactSelfImportVo.setAlternativeMail(alternativeMail);
                        continue;
                    }
                    CrmCustomerContactSelfImportVo copyContactSelfImportVo = new CrmCustomerContactSelfImportVo();
                    BeanUtil.copyProperties(contactSelfImportVo, copyContactSelfImportVo, "isDefault", "phone", "cellphone", "commonMail", "alternativeMail");
                    copyContactSelfImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
                    copyContactSelfImportVo.setCommonMail(alternativeMail);
                    copyContactSelfImportVo.setIsSplit(true);
                    while (i < alternativeMailArray.length - 1) {
                        String nextAlternativeMail = alternativeMailArray[++i];
                        // 判断重复
                        if (CharSequenceUtil.isNotBlank(commonMail) && CharSequenceUtil.equals(nextAlternativeMail, commonMail)) {
                            continue;
                        }
                        if (alternativeMailSet.contains(nextAlternativeMail)) {
                            continue;
                        }
                        alternativeMailSet.add(nextAlternativeMail);
                        ImportResult nextAlternativeMailResult = validEmail(nextAlternativeMail, importMessageMap);
                        if (Objects.nonNull(nextAlternativeMailResult)) {
                            results.add(nextAlternativeMailResult);
                        }
                        copyContactSelfImportVo.setAlternativeMail(nextAlternativeMail);
                        break;
                    }
                    contacts.add(copyContactSelfImportVo);
                }
            }
        }
        crmCustomerSelfImportVo.setContactImportVos(contacts);
    }

    private static boolean checkCustomerContactIsNull(CrmCustomerSelfImportVo crmCustomerSelfImportVo) {
        return CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getContactName()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getIsDefaultName()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getSexName()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getCommonMail()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getAlternativeMail()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getPhone()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getCellphone()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getDuty()) &&
                CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getContactRemarks());
    }

    private ImportResult validEmail(String email, Map<String, String> importMessageMap) {
        if (!DEFAULT_EMAIL_PATTERN.matcher(email).matches()) {
            return ImportResult.warn(importMessageMap.get(CUSTOMER_CONTACT_EMAIL_FORMAT_ERROR));
        }
        return null;
    }

    private void setChargeUserId(CrmCustomerSelfImportVo data, Map<String, Long> userMap, SecurityUserInfo user, Map<Integer, List<String>> errorMessageMap) {
        if (CharSequenceUtil.isBlank(data.getChargeUserNames())) {
            data.setChargeUserNames(user.getRealName());
        }
        String replace = data.getChargeUserNames().replace("，", ",");
        String[] chargeUserNameArr = replace.split(",");
        // 改为for循环
        Map<Long, String> chargeUserMap = new HashMap<>();
        for (String name : chargeUserNameArr) {
            if (CharSequenceUtil.isEmpty(name)) {
                continue;
            }
            Long userId = userMap.get(name);
            if (Objects.isNull(userId)) {
                addMessageMap(errorMessageMap, "分管人【" + name + "】不存在!", data.getRowIndex());
            } else {
                chargeUserMap.put(userId, name);
            }
        }
        if (CollUtil.isNotEmpty(chargeUserMap)) {
            data.setChargeUsers(buildChargeUsers(data, chargeUserMap, user));
        }
    }

    private List<CrmChargeUserVo> buildChargeUsers(CrmCustomerSelfImportVo data, Map<Long, String> chargeUserMap, SecurityUserInfo user) {
        List<CrmChargeUserVo> chargeUserList = new ArrayList<>();
        for (Map.Entry<Long, String> entry : chargeUserMap.entrySet()) {
            chargeUserList.add(buildChargeUser(data, entry.getKey(), entry.getValue(), Boolean.FALSE, user));
        }
        return chargeUserList;
    }

    private CrmChargeUserVo buildChargeUser(CrmCustomerSelfImportVo data, Long userId, String userName, boolean isLastChargeUser, SecurityUserInfo user) {
        CrmChargeUserVo crmChargeUser = new CrmChargeUserVo();
        crmChargeUser.setId(IdWorker.getId());
        crmChargeUser.setCustomerId(data.getCustomerId());
        crmChargeUser.setUserId(userId);
        crmChargeUser.setUserName(userName);
        crmChargeUser.setDeleteFlag(isLastChargeUser ? NormalDeleteEnum.DELETED.getKey() : NormalDeleteEnum.NORMAL.getKey());
        crmChargeUser.setTenantId(user.getTenantId());
        crmChargeUser.setCalculatedDealTime(new Date());
        crmChargeUser.setCalculatedContactTime(new Date());
        crmChargeUser.setOrgId(user.getOrgId());
        crmChargeUser.setFreeReason(CharSequenceUtil.EMPTY);
        crmChargeUser.setLastPersonCharge(isLastChargeUser);
        crmChargeUser.setContactTime(new Date());
        crmChargeUser.setDealTime(new Date());
        crmChargeUser.setFollowedUp(Boolean.FALSE);
        crmChargeUser.setFollowedUpType(FollowedUpCustomerEnum.FILING_OF_NEW_CUSTOMERS.getReasonType());
        crmChargeUser.setFollowedUpReason(CharSequenceUtil.EMPTY);
        crmChargeUser.setReleaseDate(DateUtil.offsetDay(new Date(), NumberConstants.THREE));
        crmChargeUser.setOrgId(user.getOrgId());
        crmChargeUser.setCreateBy(user.getUserId());
        crmChargeUser.setCreateTime(new Date());
        crmChargeUser.setUpdateBy(user.getUserId());
        crmChargeUser.setUpdateTime(new Date());
        return crmChargeUser;
    }

    private void oldChargeUserCheck(CrmCustomerSelfImportVo data, Map<String, Long> userMap, SecurityUserInfo user, Map<Integer, List<String>> errorMessageMap) {
        String oldChargeUserName = data.getOldChargeUserName();
        if (CharSequenceUtil.isNotBlank(oldChargeUserName)) {
            if (userMap.containsKey(oldChargeUserName)) {
                data.setOldChargeUser(buildChargeUser(data, userMap.get(oldChargeUserName), oldChargeUserName, true, user));
            } else {
                addMessageMap(errorMessageMap, "分管人【" + oldChargeUserName + "】不存在!", data.getRowIndex());
            }
        }
    }

    private void departmentCheck(CrmCustomerSelfImportVo data, Map<String, Long> deptMap, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(data.getDeptName())) {
            return;
        }
        // 部门数据设置
        String deptNames = data.getDeptName().replace("，", ",");
        String[] deptNameArray = deptNames.split(",");
        List<CrmOpenPoolDeptRelationVo> deptRelationList = new ArrayList<>();
        for (String deptName : deptNameArray) {
            if (CharSequenceUtil.isEmpty(deptName)) {
                continue;
            }
            if (deptMap.containsKey(deptName)) {
                CrmOpenPoolDeptRelationVo relation = new CrmOpenPoolDeptRelationVo();
                relation.setCustomerId(data.getCustomerId());
                relation.setDeptId(deptMap.get(deptName));
                relation.setId(IdWorker.getId());
                deptRelationList.add(relation);
            } else {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_DEPT_NOT_EXIST), deptName));
            }
        }
        data.setDeptRelationVos(deptRelationList);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doImportPrivateCustomer(ExcelMergeListener<CrmPrivateSelfImportVo> readListener,
                                        ExcelImportVo importVo,
                                        ImportProcess importProcess, List<ImportValidatorResult> irList,
                                        SecurityUserInfo user,
                                        Map<String, String> importMessageMap) {
        // 校验必填项
        checkRequired(readListener, irList, importMessageMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        Map<String, List<List<CrmPrivateSelfImportVo>>> privateDataMap = ExcelImportUtil.buildMergeMapData(importVo, readListener,
                CrmPrivateSelfImportVo::getCustomerName);
        int count = getCount(privateDataMap);
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), count));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        // 转换Vo
        Map<String, List<List<CrmCustomerSelfImportVo>>> dataMap = convertImportVo(privateDataMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 查询用户信息
        List<String> names = new ArrayList<>(dataMap.keySet());
        List<CrmCustomerBaseImportVo> dbCustomers = getCustomerImportData(names, user, CustomerStatusEnum.NORMAL, true);
        dataMap = alignCustomerNames(dataMap, dbCustomers);
        Map<Long, CrmCustomerBaseImportVo> dbCustomerMap = dbCustomers.stream()
                .collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerId, Function.identity(), (oldData, newData) -> newData));
        importProcess.setProcessWithResult(8, irList);
        importProgressService.setProgress(importProcess);
        // 校验信息并组装数据
        List<CrmCustomerSelfImportVo> insertDataList = new ArrayList<>();
        List<CrmCustomerSelfImportVo> updateDataList = new ArrayList<>();
        validAndPrivateDataMapHandler(dataMap, dbCustomers, irList, importProcess, user, insertDataList, updateDataList, importMessageMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 新增客户信息
        selfService.saveCustomerBatch(importProcess, irList, user, insertDataList, CustomerStatusEnum.NORMAL);
        // 修改客户信息
        List<String> insertDataNames = insertDataList.stream().map(CrmCustomerSelfImportVo::getCustomerName).distinct().collect(Collectors.toList());
        List<CrmCustomerBaseImportVo> insertCustomers = getCustomerImportData(insertDataNames, user, CustomerStatusEnum.NORMAL, false);
        if (CollUtil.isNotEmpty(insertCustomers)) {
            dbCustomerMap.putAll(insertCustomers.stream().collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerId, Function.identity())));
        }
        updateCustomerBatch(importProcess, irList, user, dbCustomerMap, updateDataList, CustomerStatusEnum.NORMAL);
        // 增加导入记录
        saveOperationRecord(importProcess, irList, user, insertDataList, updateDataList, count);
        // 更新档案完善率
        updateCustomerOtherInfo(importProcess, irList, insertDataList, updateDataList);
        irList.add(ImportValidatorResult.success(importMessageMap.get(ImportConstants.SUCCESS)));
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    private void updateCustomerOtherInfo(ImportProcess importProcess, List<ImportValidatorResult> irList, List<CrmCustomerSelfImportVo> insertDataList,
                                         List<CrmCustomerSelfImportVo> updateDataList) {
        Set<Long> updateCustomerIds = insertDataList.stream().map(CrmCustomerSelfImportVo::getCustomerId).collect(Collectors.toSet());
        updateCustomerIds.addAll(updateDataList.stream().map(CrmCustomerSelfImportVo::getCustomerId).collect(Collectors.toSet()));
        if (CollUtil.isEmpty(updateCustomerIds)) {
            return;
        }
        List<Long> updateCustomerIdList = updateCustomerIds.stream().toList();
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(updateCustomerIdList, CrmCompletionRateEnum.CUSTOMER_INSERT);
        // 批量保存客户到ES
        crmCustomerEsService.buildAndSaveCustomerListToEs(updateCustomerIdList);
        importProcess.setProcessWithResult(90, irList);
        importProgressService.setProgress(importProcess);
    }

    private void saveOperationRecord(ImportProcess importProcess, List<ImportValidatorResult> irList,
                                     SecurityUserInfo user, List<CrmCustomerSelfImportVo> insertDataList,
                                     List<CrmCustomerSelfImportVo> updateDataList, int count) {
        // 增加操作记录导入
        String customerCode = CollUtil.isNotEmpty(insertDataList) ? insertDataList.get(0).getCustomerCode() :
                CollUtil.isNotEmpty(updateDataList) ? updateDataList.get(0).getCustomerCode() : CharSequenceUtil.EMPTY;
        CrmOperationRecord r = new CrmOperationRecord();
        r.setId(IdWorker.getId());
        r.setCustomerCode(customerCode + "...");
        r.setUserId(user.getUserId());
        r.setUserName(user.getRealName());
        r.setTypeValue(OperateTypeEnum.IMPORT.getValue());
        r.setType(OperateTypeEnum.IMPORT.getOperateType());
        r.setReason(String.format("共导入%s条客户数据", count));
        r.setOrgId(user.getOrgId());
        r.setTenantId(user.getTenantId());
        crmOperationRecordService.getBaseMapper().saveOne(r);
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);
    }

    private void updateCustomerBatch(ImportProcess importProcess, List<ImportValidatorResult> irList, SecurityUserInfo user,
                                     Map<Long, CrmCustomerBaseImportVo> customerMap, List<CrmCustomerSelfImportVo> updateDataList,
                                     CustomerStatusEnum customerStatusEnum) {
        // 进入到修改客户档案数据
        importProcess.setProcessWithResult(70, irList);
        importProgressService.setProgress(importProcess);
        if (CollUtil.isEmpty(updateDataList)) {
            return;
        }
        List<SysEditRecord> sysEditRecordList = new ArrayList<>();
        // 获取联系方式的辅助资料
        Map<String, MAuxiliary> auxiliaryMap = auxiliaryService.getContactAuxCodeMap();
        // 获取字典数据
        Map<String, Map<String, String>> dictMap = new HashMap<>();
        Map<String, String> dealStatusDictMap = DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        dictMap.put(DictDataEnum.CRM_DEAL_STATUS.getDictType(), dealStatusDictMap);
        Map<String, String> customerTypeDictMap = DictUtils.selectDictByType(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        dictMap.put(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType(), customerTypeDictMap);
        Map<String, Object> baseDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.ID_TYPE);
        // 业务类型名称
        Map<Long, Object> businessTypeMap = mAuxiliaryService.auxiliaryDataMap(AuxiliaryConstants.BUSINESS_TYPE);
        // 需要分配的公海客户
        Map<Long, CrmCustomerBaseImportVo> allotCustomerMap = new HashMap<>();
        // 需要更新的客户数据
        Map<Long, CrmCustomerBaseImportVo> updateCustomerBaseMap = new HashMap<>();
        // 需要新增的联系人
        Map<Long, List<SysContactVo>> contactMap = new HashMap<>();
        for (CrmCustomerSelfImportVo crmCustomerSelfImportVo : updateDataList) {
            CrmCustomerBaseImportVo crmCustomerBaseImportVo = customerMap.get(crmCustomerSelfImportVo.getCustomerId());
            if (Objects.isNull(crmCustomerBaseImportVo)) {
                continue;
            }
            // 同一客户在 Excel 中有多行时，各行的修改依次叠加在同一份副本上：
            // 后面的行不会冲掉前面行的修改，相同内容也不会重复生成修改记录
            CrmCustomerBaseImportVo crmCustomerBaseImportVoCopy = updateCustomerBaseMap.get(crmCustomerSelfImportVo.getCustomerId());
            boolean repeatRow = Objects.nonNull(crmCustomerBaseImportVoCopy);
            if (!repeatRow) {
                crmCustomerBaseImportVoCopy = crmCustomerBaseImportVo.deepClone();
            }
            // 客户基础信息对比
            sysEditRecordList.addAll(buildCustomerBaseEditRecordList(crmCustomerBaseImportVoCopy, crmCustomerSelfImportVo, dictMap, businessTypeMap, user));
            // 客户详细信息对比
            sysEditRecordList.addAll(buildCustomerDetailEditRecordList(crmCustomerBaseImportVoCopy.getDetail(), crmCustomerSelfImportVo, baseDataMap, user));
            if (customerStatusEnum.equals(CustomerStatusEnum.PUBLIC)) {
                // 公海客户部门对比
                sysEditRecordList.addAll(buildOpenPoolDeptEditRecordList(crmCustomerBaseImportVo, crmCustomerBaseImportVoCopy,
                        crmCustomerSelfImportVo, repeatRow, user));
            }
            // 客户联系人组装
            buildCustomerContact(crmCustomerBaseImportVoCopy, crmCustomerSelfImportVo, contactMap, user, auxiliaryMap);
            // 是否是公海的客户
            if (Boolean.TRUE.equals(crmCustomerSelfImportVo.getIsNeedAllot())) {
                sysEditRecordList.addAll(buildCustomerChargeUserEditRecordList(crmCustomerBaseImportVoCopy, crmCustomerSelfImportVo, allotCustomerMap, user));
            }
            updateCustomerBaseMap.put(crmCustomerBaseImportVoCopy.getCustomerId(), crmCustomerBaseImportVoCopy);
        }
        // 修改客户信息
        batchUpdate(updateCustomerBaseMap, allotCustomerMap, contactMap, user);
        // 保存客户信息修改记录
        if (CollUtil.isNotEmpty(sysEditRecordList)) {
            MybatisEditRecordTableNameHandler.setTablePrefix(TablePreFixEnum.CRM.getTablePreFix());
            sysEditRecordService.getBaseMapper().insertBatch(sysEditRecordList);
        }
        importProcess.setProcessWithResult(75, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 公海客户所属部门、原分管人对比。
     * <p>部门与原分管人在副本上记录的是「本次要保存的值」（无需保存时为空），同一客户的后续行按数据库原值重新对比；
     * 前面的行已确定要保存的值时，后续行不再改动，也不重复生成修改记录。</p>
     *
     * @param dbCustomer 数据库中的客户（未经本次导入修改）
     * @param copy       本次导入累积修改的客户副本
     * @param row        当前导入行
     * @param repeatRow  是否为同一客户的后续行
     * @param user       当前用户
     * @return 修改记录
     */
    private List<SysEditRecord> buildOpenPoolDeptEditRecordList(CrmCustomerBaseImportVo dbCustomer, CrmCustomerBaseImportVo copy,
                                                                CrmCustomerSelfImportVo row, boolean repeatRow, SecurityUserInfo user) {
        if (!repeatRow) {
            return buildCustomerDeptEditRecordList(copy, row, user);
        }
        List<CrmOpenPoolDeptRelationVo> pendingDepts = copy.getDeptList();
        CrmChargeUser pendingOldChargeUser = copy.getOldChargeUser();
        if (CollUtil.isNotEmpty(pendingDepts) || Objects.nonNull(pendingOldChargeUser)) {
            return new ArrayList<>();
        }
        copy.setDeptList(dbCustomer.getDeptList());
        copy.setOldChargeUser(dbCustomer.getOldChargeUser());
        return buildCustomerDeptEditRecordList(copy, row, user);
    }

    private List<SysEditRecord> buildCustomerChargeUserEditRecordList(CrmCustomerBaseImportVo crmCustomerBaseImportVo,
                                                                      CrmCustomerSelfImportVo crmCustomerSelfImportVo,
                                                                      Map<Long, CrmCustomerBaseImportVo> allotCustomerMap,
                                                                      SecurityUserInfo user) {
        List<SysEditRecord> result = new ArrayList<>();
        List<CrmChargeUserVo> newChargeUsers = crmCustomerSelfImportVo.getChargeUsers();
        if (CollUtil.isEmpty(newChargeUsers)) {
            return result;
        }
        String newChargeUserName = newChargeUsers.stream().map(CrmChargeUserVo::getUserName).collect(Collectors.joining(StrPool.COMMA));
        result.add(buildEditRecord(crmCustomerSelfImportVo, "", newChargeUserName,
                PlateNameEnum.BASE, user, "CrmEditDataVo.chargeUserName"));
        // 设置客户分管人
        crmCustomerBaseImportVo.setCrmChargeUserList(newChargeUsers);
        allotCustomerMap.put(crmCustomerBaseImportVo.getCustomerId(), crmCustomerBaseImportVo);
        return result;
    }

    private void batchUpdate(Map<Long, CrmCustomerBaseImportVo> customerMap, Map<Long, CrmCustomerBaseImportVo> allotCustomerMap,
                             Map<Long, List<SysContactVo>> contactMap, SecurityUserInfo user) {
        List<CrmCustomerBase> updateBases = new ArrayList<>();
        List<CrmCustomerDetail> updateDetails = new ArrayList<>();
        List<SysContact> updateContacts = new ArrayList<>();
        List<ContactTypeFiledValue> contactTypeFiledValues = new ArrayList<>();
        List<CrmChargeUser> updateChargeUsers = new ArrayList<>();
        List<CrmOpenPoolDeptRelation> updateDeptRelations = new ArrayList<>();
        for (CrmCustomerBaseImportVo crmCustomerBaseImportVo : customerMap.values()) {
            crmCustomerBaseImportVo.setUpdateBy(user.getUserId());
            updateBases.add(crmCustomerBaseImportVo);
            updateDetails.add(crmCustomerBaseImportVo.getDetail());
            List<SysContactVo> sysContactVos = contactMap.get(crmCustomerBaseImportVo.getCustomerId());
            if (Objects.nonNull(crmCustomerBaseImportVo.getOldChargeUser())) {
                updateChargeUsers.add(crmCustomerBaseImportVo.getOldChargeUser());
            }
            if (CollUtil.isNotEmpty(crmCustomerBaseImportVo.getDeptList())) {
                updateDeptRelations.addAll(crmCustomerBaseImportVo.getDeptList());
            }
            if (CollUtil.isNotEmpty(sysContactVos)) {
                for (SysContactVo sysContactVo : sysContactVos) {
                    SysContact sysContact = new SysContact();
                    BeanUtil.copyProperties(sysContactVo, sysContact);
                    sysContact.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                    sysContact.setUpdateTime(new Date());
                    sysContact.setUpdateBy(sysContactVo.getCreateBy());
                    // 联系邮箱
                    if (CharSequenceUtil.isNotBlank(sysContactVo.getCommonMail())) {
                        sysContact.setEnableCommonMerge(true);
                        sysContact.setCommonUpdateTime(new Date());
                    }
                    // 备用邮箱
                    if (CharSequenceUtil.isNotBlank(sysContactVo.getAlternativeMail())) {
                        sysContact.setEnableAlternativeMerge(true);
                        sysContact.setAlternativeUpdateTime(new Date());
                    }
                    updateContacts.add(sysContact);
                    List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
                    if (CollUtil.isNotEmpty(contactTypeList)) {
                        contactTypeFiledValues.addAll(contactTypeList);
                    }
                }
            }
        }
        if (CollUtil.isNotEmpty(updateBases)) {
            baseService.getBaseMapper().batchUpdateImport(updateBases);
        }
        if (CollUtil.isNotEmpty(updateDetails)) {
            detailService.getBaseMapper().batchUpdateImport(updateDetails);
            crmCustomerWebsiteCleanService.replaceByCustomerIds(updateDetails.stream()
                    .map(CrmCustomerDetail::getCustomerId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList());
        }
        if (CollUtil.isNotEmpty(updateContacts)) {
            contactService.getBaseMapper().insertBatch(updateContacts);
        }
        if (CollUtil.isNotEmpty(contactTypeFiledValues)) {
            contactTypeFiledValueService.getBaseMapper().insertBatch(contactTypeFiledValues);
        }
        // 公海最后分管人
        if (CollUtil.isNotEmpty(updateChargeUsers)) {
            chargeUserService.getBaseMapper().saveChargeUserBatch(updateChargeUsers);
        }
        // 公海部门处理
        if (CollUtil.isNotEmpty(updateDeptRelations)) {
            crmOpenPoolDeptRelationService.getBaseMapper().saveBatch(updateDeptRelations);
        }
        // 分配客户
        if (CollUtil.isNotEmpty(allotCustomerMap)) {
            openPoolService.allotImportCustomer(allotCustomerMap.values(), user);
        }
    }

    private void buildCustomerContact(CrmCustomerBaseImportVo crmCustomerBaseImportVo,
                                      CrmCustomerSelfImportVo crmCustomerSelfImportVo,
                                      Map<Long, List<SysContactVo>> contactMap,
                                      SecurityUserInfo user, Map<String, MAuxiliary> auxiliaryMap) {
        List<CrmCustomerContactSelfImportVo> contactImportVos = crmCustomerSelfImportVo.getContactImportVos();
        if (CollUtil.isEmpty(contactImportVos)) {
            return;
        }
        List<SysContactVo> excelContactVos = contactMap.get(crmCustomerBaseImportVo.getCustomerId());
        List<SysContactVo> contactVos = CollUtil.isEmpty(excelContactVos) ? new ArrayList<>() : new ArrayList<>(excelContactVos);
        for (CrmCustomerContactSelfImportVo contactImportVo : contactImportVos) {
            contactVos.add(buildSaveSysContact(contactImportVo, user, auxiliaryMap, crmCustomerBaseImportVo));
        }
        contactMap.put(crmCustomerBaseImportVo.getCustomerId(), contactVos);
    }

    private SysContactVo buildSaveSysContact(CrmCustomerContactSelfImportVo contactImportVo, SecurityUserInfo user,
                                             Map<String, MAuxiliary> auxiliaryMap, CrmCustomerBaseImportVo crmCustomerBaseImportVo) {
        List<ContactTypeFiledValue> contactTypeList = new ArrayList<>();
        // 联系人新增
        SysContactVo sysContact = new SysContactVo();
        BeanUtil.copyProperties(contactImportVo, sysContact);
        sysContact.setContactId(IdWorker.getId());
        sysContact.setModuleId(crmCustomerBaseImportVo.getCustomerId());
        sysContact.setOrgId(user.getOrgId());
        sysContact.setTenantId(user.getTenantId());
        sysContact.setModuleName(ModuleConstants.CUSTOMER);
        sysContact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
        sysContact.setCreateTime(new Date());
        // 创建人
        if (Objects.isNull(sysContact.getCreateBy())) {
            sysContact.setCreateBy(user.getUserId());
        }
        //电话
        if (CharSequenceUtil.isNotBlank(contactImportVo.getPhone())) {
            contactTypeList.add(buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.LANDLINE_PHONE, contactImportVo.getPhone()));
        }
        //手机
        if (CharSequenceUtil.isNotBlank(contactImportVo.getCellphone())) {
            contactTypeList.add(buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.PHONE, contactImportVo.getCellphone()));
        }
        sysContact.setContactTypeList(contactTypeList);
        return sysContact;
    }

    private List<SysEditRecord> buildCustomerDeptEditRecordList(CrmCustomerBaseImportVo crmCustomerBaseImportVo, CrmCustomerSelfImportVo crmCustomerSelfImportVo,
                                                                SecurityUserInfo user) {
        List<SysEditRecord> result = new ArrayList<>();
        if (!crmCustomerBaseImportVo.getCustomerStatus().equals(CustomerStatusEnum.PUBLIC.getValue())) {
            return result;
        }
        // 原所属部门
        List<CrmOpenPoolDeptRelationVo> oldDeptRelationVos = crmCustomerBaseImportVo.getDeptList();
        // 原分管人
        CrmChargeUser oldCrmChargeUser = crmCustomerBaseImportVo.getOldChargeUser();
        List<CrmOpenPoolDeptRelationVo> deptRelationVos = crmCustomerSelfImportVo.getDeptRelationVos();
        if (CollUtil.isEmpty(oldDeptRelationVos) && CollUtil.isNotEmpty(deptRelationVos)) {
            String newDeptName = deptRelationVos.stream().map(CrmOpenPoolDeptRelationVo::getDeptName).collect(Collectors.joining(StrPool.COMMA));
            result.add(buildEditRecord(crmCustomerSelfImportVo, "", newDeptName,
                    PlateNameEnum.BASE, user, "CrmEditDataVo.deptName"));
            crmCustomerBaseImportVo.setDeptList(deptRelationVos);
        } else {
            crmCustomerBaseImportVo.setDeptList(null);
        }
        CrmChargeUser newChargeUser = crmCustomerSelfImportVo.getOldChargeUser();
        if (Objects.isNull(oldCrmChargeUser) && Objects.nonNull(newChargeUser)) {
            newChargeUser.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
            crmCustomerBaseImportVo.setOldChargeUser(newChargeUser);
            // 如果原分管人已更新，则将原所属部门也更新
            if (CollUtil.isEmpty(crmCustomerBaseImportVo.getDeptList())) {
                List<SysUserDeptRespVo> userDeptRespVos = sysDeptService.deptByUserIds(Lists.newArrayList(newChargeUser.getUserId()));
                String newDeptName = userDeptRespVos.stream().flatMap(u -> u.getDepts().stream().map(SysDept::getDeptName)).collect(Collectors.joining(StrPool.COMMA));
                result.add(buildEditRecord(crmCustomerSelfImportVo, "", newDeptName,
                        PlateNameEnum.BASE, user, "CrmEditDataVo.deptName"));
                crmCustomerBaseImportVo.setDeptList(buildOpenPoolDeptRelation(userDeptRespVos, Lists.newArrayList(newChargeUser)));
            }
        } else {
            crmCustomerBaseImportVo.setOldChargeUser(null);
        }
        return result;
    }

    private List<CrmOpenPoolDeptRelationVo> buildOpenPoolDeptRelation(List<SysUserDeptRespVo> userDeptRespVos, List<CrmChargeUser> chargeUserList) {
        List<CrmOpenPoolDeptRelationVo> deptRelationList = new ArrayList<>();
        if (CollUtil.isEmpty(userDeptRespVos)) {
            return deptRelationList;
        }
        Map<Long, List<SysDept>> userDeptMap = userDeptRespVos.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts, (v1, v2) -> v2));
        for (CrmChargeUser crmChargeUser : chargeUserList) {
            Long chargeUserId = crmChargeUser.getUserId();
            if (userDeptMap.containsKey(chargeUserId)) {
                List<SysDept> deptList = userDeptMap.get(chargeUserId);
                if (CollUtil.isEmpty(deptList)) {
                    continue;
                }
                for (SysDept sysDept : deptList) {
                    CrmOpenPoolDeptRelationVo relation = new CrmOpenPoolDeptRelationVo();
                    relation.setId(IdWorker.getId());
                    relation.setCustomerId(crmChargeUser.getCustomerId());
                    relation.setDeptId(sysDept.getDeptId());
                    relation.setDeptName(sysDept.getDeptName());
                    deptRelationList.add(relation);
                }
            }
        }
        return deptRelationList;
    }

    private List<SysEditRecord> buildCustomerDetailEditRecordList(CrmCustomerDetail detail, CrmCustomerSelfImportVo crmCustomerSelfImportVo,
                                                                  Map<String, Object> baseDataMap, SecurityUserInfo user) {
        List<SysEditRecord> sysEditRecordList = new ArrayList<>();
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getCountryName()) && notStrEqual(detail.getCountryName(), crmCustomerSelfImportVo.getCountryName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getCountryName(), crmCustomerSelfImportVo.getCountryName(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.countryPair"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getBusinessAddress()) && notStrEqual(detail.getBusinessAddress(), crmCustomerSelfImportVo.getBusinessAddress())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getBusinessAddress(), crmCustomerSelfImportVo.getBusinessAddress(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.businessAddress"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getTelephone()) && notStrEqual(detail.getTelephone(), crmCustomerSelfImportVo.getTelephone())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getTelephone(), crmCustomerSelfImportVo.getTelephone(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.telephone"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getLegalPerson()) && notStrEqual(detail.getLegalPerson(), crmCustomerSelfImportVo.getLegalPerson())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getLegalPerson(), crmCustomerSelfImportVo.getLegalPerson(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.legalPerson"));
        }
        if (Objects.nonNull(crmCustomerSelfImportVo.getEstablishDate()) && ObjectUtil.notEqual(detail.getEstablishDate(), crmCustomerSelfImportVo.getEstablishDate())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    DateUtil.formatDate(detail.getEstablishDate()), DateUtil.formatDate(crmCustomerSelfImportVo.getEstablishDate()),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.establishDate"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getPostCode()) && notStrEqual(detail.getPostCode(), crmCustomerSelfImportVo.getPostCode())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getPostCode(), crmCustomerSelfImportVo.getPostCode(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.postCode"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getWebsite()) && notStrEqual(detail.getWebsite(), crmCustomerSelfImportVo.getWebsite())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getWebsite(), crmCustomerSelfImportVo.getWebsite(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.website"));
        }
        if (Objects.nonNull(crmCustomerSelfImportVo.getCertificatesType()) &&
                ObjectUtil.notEqual(detail.getCertificatesType(), crmCustomerSelfImportVo.getCertificatesType())) {
            String oldValue = Objects.isNull(detail.getCertificatesType()) ? "" : (String) baseDataMap.get(String.valueOf(detail.getCertificatesType()));
            String newValue = (String) baseDataMap.get(String.valueOf(crmCustomerSelfImportVo.getCertificatesType()));
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo, oldValue, newValue,
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.certificatesTypePair"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getCertificatesNo()) && notStrEqual(detail.getCertificatesNo(), crmCustomerSelfImportVo.getCertificatesNo())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getCertificatesNo(), crmCustomerSelfImportVo.getCertificatesNo(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.certificatesNo"));
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getBusinessScope()) && notStrEqual(detail.getBusinessScope(), crmCustomerSelfImportVo.getBusinessScope())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    detail.getBusinessScope(), crmCustomerSelfImportVo.getBusinessScope(),
                    PlateNameEnum.DETAIL, user, "CrmEditDataVo.businessScope"));
        }
        String dbRemarks = detail.getRemarks();
        BeanUtil.copyProperties(crmCustomerSelfImportVo, detail, CopyOptions.create().setIgnoreNullValue(true));
        // 备注、公司简介不覆盖：追加在原内容后面
        detail.setRemarks(ImportText.append(dbRemarks, crmCustomerSelfImportVo.getRemarks(), REMARKS_MAX_LENGTH));
        detail.setCompanyProfile(ImportText.append(detail.getCompanyProfile(), enNameProfile(crmCustomerSelfImportVo.getCustomerEnName()),
                COMPANY_PROFILE_MAX_LENGTH));
        return sysEditRecordList;
    }

    /**
     * 英文名写进公司简介的内容
     *
     * @param customerEnName 导入的英文名称
     * @return 「英文名：xxx」，未填写英文名时为 null
     */
    static String enNameProfile(String customerEnName) {
        return CharSequenceUtil.isBlank(customerEnName) ? null : EN_NAME_PREFIX + customerEnName.trim();
    }


    /**
     * 客户名称按数据库的比较规则对齐：数据库排序规则不区分全角半角、大小写，按名称查询时
     * 「XX（中山）有限公司」会查出已有的「XX(中山)有限公司」，但程序里按字符串精确比对会当成新客户再建一个。
     * 这里把这类名称改成数据库里已有客户的写法；文件里多种写法的同一客户也合并为一个，避免重复建客户。
     *
     * @param dataMap     按客户名称分组的导入数据
     * @param dbCustomers 按名称查询到的已有客户
     * @return 按对齐后的名称分组的导入数据
     */
    static Map<String, List<List<CrmCustomerSelfImportVo>>> alignCustomerNames(Map<String, List<List<CrmCustomerSelfImportVo>>> dataMap,
                                                                               List<CrmCustomerBaseImportVo> dbCustomers) {
        Set<String> dbNames = new HashSet<>();
        Map<String, String> canonicalNames = new HashMap<>();
        for (CrmCustomerBaseImportVo dbCustomer : dbCustomers) {
            dbNames.add(dbCustomer.getCustomerName());
            canonicalNames.putIfAbsent(ImportText.matchKey(dbCustomer.getCustomerName()), dbCustomer.getCustomerName());
        }
        Map<String, List<List<CrmCustomerSelfImportVo>>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<List<CrmCustomerSelfImportVo>>> entry : dataMap.entrySet()) {
            String name = entry.getKey();
            String target = dbNames.contains(name) ? name : canonicalNames.computeIfAbsent(ImportText.matchKey(name), k -> name);
            if (!target.equals(name)) {
                entry.getValue().forEach(rows -> rows.forEach(row -> row.setCustomerName(target)));
            }
            result.computeIfAbsent(target, k -> new ArrayList<>()).addAll(entry.getValue());
        }
        return result;
    }


    private List<SysEditRecord> buildCustomerBaseEditRecordList(CrmCustomerBaseImportVo crmCustomerBaseImportVo, CrmCustomerSelfImportVo crmCustomerSelfImportVo,
                                                                Map<String, Map<String, String>> dictMap, Map<Long, Object> businessTypeMap, SecurityUserInfo user) {
        Map<String, String> customerTypeDictMap = dictMap.get(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        List<SysEditRecord> sysEditRecordList = new ArrayList<>();
        List<String> editFields = Lists.newArrayList();
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getCustomerShortName()) &&
                notStrEqual(crmCustomerBaseImportVo.getCustomerShortName(), crmCustomerSelfImportVo.getCustomerShortName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    crmCustomerBaseImportVo.getCustomerShortName(), crmCustomerSelfImportVo.getCustomerShortName(),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.customerShortName"));
            editFields.add("customerShortName");
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getTraceStatusName()) &&
                notStrEqual(crmCustomerBaseImportVo.getTraceStatusName(), crmCustomerSelfImportVo.getTraceStatusName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    crmCustomerBaseImportVo.getTraceStatusName(), crmCustomerSelfImportVo.getTraceStatusName(),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.traceStatusPair"));
            editFields.add("traceStatusName");
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getDealStatus()) && notStrEqual(crmCustomerBaseImportVo.getDealStatus(), crmCustomerSelfImportVo.getDealStatus())) {
            // 成交状态需转文案（已成交/未成交）后再落修改记录，与正常编辑路径 handlerDealStatus 保持一致，
            // 否则修改记录弹窗会直接展示原始值 1/0
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    CustomerDealStatusEnum.getDealStatusExplainByValue(crmCustomerBaseImportVo.getDealStatus()),
                    CustomerDealStatusEnum.getDealStatusExplainByValue(crmCustomerSelfImportVo.getDealStatus()),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.dealStatusPair"));
            editFields.add("dealStatus");
        }
        if (Objects.nonNull(crmCustomerSelfImportVo.getCustomerLevel()) && ObjectUtil.notEqual(crmCustomerBaseImportVo.getCustomerLevel(), crmCustomerSelfImportVo.getCustomerLevel())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    CustomerLevelEnum.getLevelByValue(crmCustomerBaseImportVo.getCustomerLevel()), CustomerLevelEnum.getLevelByValue(crmCustomerSelfImportVo.getCustomerLevel()),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.customerLevelName"));
            editFields.add("customerLevel");
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getCustomerSourceName())
                && notStrEqual(crmCustomerBaseImportVo.getCustomerSourceName(), crmCustomerSelfImportVo.getCustomerSourceName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    crmCustomerBaseImportVo.getCustomerSourceName(), crmCustomerSelfImportVo.getCustomerSourceName(),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.customerSourceName"));
            editFields.add("customerSource");
            editFields.add("customerSourceName");
            editFields.add("customerSourceType");
        }
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getCustomerTypeName()) && notStrEqual(crmCustomerBaseImportVo.getCustomerTypeName(), crmCustomerSelfImportVo.getCustomerTypeName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    customerTypeDictMap.getOrDefault(crmCustomerBaseImportVo.getCustomerType(), crmCustomerBaseImportVo.getCustomerTypeName()),
                    customerTypeDictMap.getOrDefault(crmCustomerSelfImportVo.getCustomerType(), crmCustomerSelfImportVo.getCustomerTypeName()),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.customerTypePair"));
            editFields.add("customerType");
            editFields.add("customerTypeName");
        }
        if (Objects.nonNull(crmCustomerSelfImportVo.getBusinessTypeName()) && ObjectUtil.notEqual(crmCustomerBaseImportVo.getBusinessTypeName(), crmCustomerSelfImportVo.getBusinessTypeName())) {
            sysEditRecordList.add(buildEditRecord(crmCustomerSelfImportVo,
                    (String) businessTypeMap.getOrDefault(crmCustomerBaseImportVo.getBusinessType(), crmCustomerBaseImportVo.getBusinessTypeName()),
                    (String) businessTypeMap.getOrDefault(crmCustomerSelfImportVo.getBusinessType(), crmCustomerSelfImportVo.getBusinessTypeName()),
                    PlateNameEnum.BASE, user, "CrmEditDataVo.businessTypePair"));
            editFields.add("businessType");
            editFields.add("businessTypeName");
        }
        BeanUtil.copyProperties(crmCustomerSelfImportVo, crmCustomerBaseImportVo,
                CopyOptions.create().setIgnoreNullValue(true).setPropertiesFilter((field, value) -> editFields.contains(field.getName())));
        return sysEditRecordList;
    }


    private boolean notStrEqual(String old, String newValue) {
        if (Objects.isNull(old)) {
            old = CharSequenceUtil.EMPTY;
        }
        if (Objects.isNull(newValue)) {
            newValue = CharSequenceUtil.EMPTY;
        }
        return !old.equals(newValue);
    }

    /**
     * 组装客户导入产生的修改记录
     *
     * @param crmCustomerSelfImportVo 导入数据
     * @param oldValue                修改前值
     * @param newValue                修改后值
     * @param plateNameEnum           板块
     * @param user                    当前用户
     * @param i18nKey                 字段i18nKey（必须是国际化key，不可写中文，
     *                                否则修改记录读取侧 messageSource.getMessage 会抛 NoSuchMessageException 导致接口500）
     * @return 修改记录
     */
    private SysEditRecord buildEditRecord(CrmCustomerSelfImportVo crmCustomerSelfImportVo, String oldValue, String newValue,
                                          PlateNameEnum plateNameEnum, SecurityUserInfo user, String i18nKey) {
        SysEditRecord sysEditRecord = new SysEditRecord();
        sysEditRecord.setDataId(crmCustomerSelfImportVo.getCustomerId());
        sysEditRecord.setDataCode(crmCustomerSelfImportVo.getCustomerCode());
        sysEditRecord.setOperateType(String.valueOf(OperateTypeEnum.EDIT.getValue()));
        sysEditRecord.setOperateBy(user.getUserId());
        sysEditRecord.setOperateName(user.getRealName());
        sysEditRecord.setOperateAccount(user.getUserNo());
        sysEditRecord.setTenantId(user.getTenantId());
        sysEditRecord.setAfterEdit(newValue);
        sysEditRecord.setBeforeEdit(oldValue);
        sysEditRecord.setFieldName(i18nKey);
        sysEditRecord.setFieldType(FieldTypeEnum.STRING.getType());
        sysEditRecord.setOperateTime(new Date());
        sysEditRecord.setId(IdWorker.getId());
        // 填充板块名称：存枚举value，读取侧按value转i18nKey
        sysEditRecord.setPlateName(String.valueOf(plateNameEnum.getValue()));
        return sysEditRecord;
    }

    /**
     * 按客户名称查询本组织已有客户及其明细、联系人、分管人
     *
     * @param names              客户名称
     * @param user               当前用户
     * @param customerStatusEnum 导入类型（私海 / 公海）
     * @param withContactWays    是否同时查出联系人的电话（用于联系方式去重）
     * @return 已有客户
     */
    private List<CrmCustomerBaseImportVo> getCustomerImportData(List<String> names, SecurityUserInfo user, CustomerStatusEnum customerStatusEnum,
                                                                boolean withContactWays) {
        List<CrmCustomerBaseImportVo> result = new ArrayList<>();
        Map<String, CrmCustomerBase> customerBaseMap = new HashMap<>(names.size());
        List<List<String>> namePartition = ListUtil.partition(names, NumberConstants.FIVE_HUNDRED);
        for (List<String> partNames : namePartition) {
            List<CrmCustomerBase> crmCustomerBases = baseService.getBaseMapper().selectImportByCustomerName(partNames, user.getOrgId());
            if (CollUtil.isNotEmpty(crmCustomerBases)) {
                customerBaseMap.putAll(crmCustomerBases.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerName, Function.identity(), (old, newValue) -> newValue)));
            }
        }
        if (CollUtil.isEmpty(customerBaseMap)) {
            return result;
        }
        List<CrmCustomerBase> allCustomerBase = new ArrayList<>(customerBaseMap.values());
        List<List<CrmCustomerBase>> customerPartition = ListUtil.partition(allCustomerBase, NumberConstants.ONE_THOUSAND);
        for (List<CrmCustomerBase> partCustomers : customerPartition) {
            List<Long> partCustomerIds = partCustomers.stream().map(CrmCustomerBase::getCustomerId).toList();
            // 客户明细信息
            List<CrmCustomerDetail> customerDetail = detailService.getCustomerDetailByCustomerIds(partCustomerIds);
            Map<Long, CrmCustomerDetail> detailMap = customerDetail.stream().collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, Function.identity(), (old, newValue) -> newValue));
            // 客户联系人信息
            List<SysContactVo> sysContactList = contactService.getContactsByModuleIds(partCustomerIds);
            if (withContactWays) {
                fillContactWays(sysContactList);
            }
            Map<Long, List<SysContactVo>> contactMap = sysContactList.stream().collect(Collectors.groupingBy(SysContactVo::getModuleId));
            // 客户分管人信息
            Map<Long, List<CrmChargeUserVo>> chargeUserMap = new HashMap<>();
            if (customerStatusEnum.equals(CustomerStatusEnum.NORMAL)) {
                List<CrmChargeUserVo> chargeUserList = chargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(partCustomerIds);
                chargeUserMap = chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
            }
            // 原分管人
            Map<Long, CrmChargeUserVo> oldChargeUserMap = new HashMap<>();
            // 部门
            Map<Long, List<CrmOpenPoolDeptRelationVo>> openPoolDeptMap = new HashMap<>();
            if (customerStatusEnum.equals(CustomerStatusEnum.PUBLIC)) {
                // 客户原分管人信息
                CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
                crmChargeUserSelVo.setCustomerIds(partCustomerIds);
                crmChargeUserSelVo.setLastPersonCharge(true);
                crmChargeUserSelVo.setOrgId(user.getOrgId());
                crmChargeUserSelVo.setTenantId(user.getTenantId());
                List<CrmChargeUserVo> chargeUserList = chargeUserService.getBaseMapper().selectByCrmChargeUserDTO(crmChargeUserSelVo);
                oldChargeUserMap = chargeUserList.stream().collect(Collectors.toMap(CrmChargeUserVo::getCustomerId, Function.identity(), (v1, v2) -> v1));
                List<CrmOpenPoolDeptRelationVo> openPoolDepts = crmOpenPoolDeptRelationService.getOpenPoolDeptsByCustomerIds(partCustomerIds);
                openPoolDeptMap = openPoolDepts.stream().collect(Collectors.groupingBy(CrmOpenPoolDeptRelationVo::getCustomerId));
            }
            // 组装数据
            for (CrmCustomerBase crmCustomerBase : partCustomers) {
                CrmCustomerBaseImportVo crmCustomerBaseImportVo = new CrmCustomerBaseImportVo();
                BeanUtil.copyProperties(crmCustomerBase, crmCustomerBaseImportVo);
                crmCustomerBaseImportVo.setDetail(detailMap.get(crmCustomerBase.getCustomerId()));
                crmCustomerBaseImportVo.setSysContactList(contactMap.get(crmCustomerBase.getCustomerId()));
                crmCustomerBaseImportVo.setCrmChargeUserList(chargeUserMap.get(crmCustomerBase.getCustomerId()));
                if (crmCustomerBase.getCustomerStatus().equals(CustomerStatusEnum.PUBLIC.getValue())) {
                    crmCustomerBaseImportVo.setOldChargeUser(oldChargeUserMap.get(crmCustomerBase.getCustomerId()));
                    crmCustomerBaseImportVo.setDeptList(openPoolDeptMap.get(crmCustomerBase.getCustomerId()));
                }
                result.add(crmCustomerBaseImportVo);
            }
        }
        return result;
    }

    /**
     * 为联系人补上手机、座机等联系方式（联系人查询本身不带这些值）
     *
     * @param contacts 联系人
     */
    private void fillContactWays(List<SysContactVo> contacts) {
        if (CollUtil.isEmpty(contacts)) {
            return;
        }
        List<Long> contactIds = contacts.stream().map(SysContactVo::getContactId).filter(Objects::nonNull).distinct().toList();
        Map<Long, List<ContactTypeFiledValue>> wayMap = new HashMap<>(contactIds.size());
        for (List<Long> partIds : ListUtil.partition(contactIds, NumberConstants.ONE_THOUSAND)) {
            contactTypeFiledValueService.getBaseMapper().selectListByContactIds(partIds)
                    .forEach(v -> wayMap.computeIfAbsent(v.getContactId(), k -> new ArrayList<>()).add(v));
        }
        contacts.forEach(c -> c.setContactTypeList(wayMap.getOrDefault(c.getContactId(), new ArrayList<>())));
    }

    public void saveCustomerBatch(ImportProcess importProcess, List<ImportValidatorResult> irList, SecurityUserInfo user,
                                  List<CrmCustomerSelfImportVo> insertDataList, CustomerStatusEnum customerStatusEnum) {
        // 进入到新增/修改客户档案数据子
        if (CollUtil.isEmpty(insertDataList)) {
            return;
        }
        // 构建客户档案
        List<CrmCustomerBase> baseList = buildBase(insertDataList, customerStatusEnum, user);
        if (CollUtil.isEmpty(baseList)) {
            return;
        }
        baseService.getBaseMapper().saveCrmBaseBatch(baseList);
        importProcess.setProcessWithResult(35, irList);
        importProgressService.setProgress(importProcess);
        // 保存分管人
        if (customerStatusEnum.equals(CustomerStatusEnum.NORMAL)) {
            List<CrmChargeUserVo> chargeUserList = insertDataList.stream().filter(h -> CollUtil.isNotEmpty(h.getChargeUsers()))
                    .flatMap(h -> h.getChargeUsers().stream()).toList();
            saveBatchChargeUsers(chargeUserList);
        }
        importProcess.setProcessWithResult(40, irList);
        importProgressService.setProgress(importProcess);
        // 公海客户处理
        if (customerStatusEnum.equals(CustomerStatusEnum.PUBLIC)) {
            // 公海最后分管人
            List<CrmChargeUser> chargeUserList = insertDataList.stream().map(CrmCustomerSelfImportVo::getOldChargeUser)
                    .filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(chargeUserList)) {
                chargeUserService.getBaseMapper().saveChargeUserBatch(chargeUserList);
            }
            // 公海客户处理
            List<CrmCustomerBase> openPoolCustomers = baseList.stream()
                    .filter(b -> Objects.equals(b.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue())).toList();
            handlerOpenPool(openPoolCustomers, user);
            // 公海部门处理
            List<CrmOpenPoolDeptRelationVo> openPoolDeptRelationList = insertDataList.stream().filter(h -> CollUtil.isNotEmpty(h.getDeptRelationVos()))
                    .flatMap(h -> h.getDeptRelationVos().stream()).toList();
            List<CrmOpenPoolDeptRelation> openPoolDeptRelations = new ArrayList<>();
            if (CollUtil.isEmpty(openPoolDeptRelationList)) {
                if (CollUtil.isNotEmpty(chargeUserList)) {
                    List<Long> chargeUserIds = chargeUserList.stream().map(CrmChargeUser::getUserId).distinct().toList();
                    List<SysUserDeptRespVo> userDeptRespVos = sysDeptService.deptByUserIds(chargeUserIds);
                    List<CrmOpenPoolDeptRelationVo> deptRelationVos = buildOpenPoolDeptRelation(userDeptRespVos, chargeUserList);
                    if (CollUtil.isNotEmpty(deptRelationVos)) {
                        openPoolDeptRelations = deptRelationVos.stream().map(r -> {
                            CrmOpenPoolDeptRelation openPoolDeptRelation = new CrmOpenPoolDeptRelation();
                            BeanUtil.copyProperties(r, openPoolDeptRelation);
                            return openPoolDeptRelation;
                        }).toList();
                    }
                }
            } else {
                openPoolDeptRelations = openPoolDeptRelationList.stream().map(r -> {
                    CrmOpenPoolDeptRelation openPoolDeptRelation = new CrmOpenPoolDeptRelation();
                    BeanUtil.copyProperties(r, openPoolDeptRelation);
                    return openPoolDeptRelation;
                }).toList();
            }
            if (CollUtil.isNotEmpty(openPoolDeptRelations)) {
                crmOpenPoolDeptRelationService.getBaseMapper().saveBatch(openPoolDeptRelations);
            }
        }
        // 构建客户详情
        List<CrmCustomerDetail> detailList = getCrmCustomerDetails(user.getUserId(), user.getTenantId(), insertDataList);
        if (CollUtil.isNotEmpty(detailList)) {
            detailService.getBaseMapper().saveCrmDetailBatch(detailList);
            crmCustomerWebsiteCleanService.replaceByCustomerIds(detailList.stream()
                    .map(CrmCustomerDetail::getCustomerId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList());
        }
        importProcess.setProcessWithResult(50, irList);
        importProgressService.setProgress(importProcess);
        // 构建客户联系人
        insertContactHandler(insertDataList, user);
        importProcess.setProcessWithResult(60, irList);
        importProgressService.setProgress(importProcess);
        //保存导入批次
        importBatchService.saveImportBatch(BizSourceBillTypeEnum.CUSTOMER.getValue(),
                baseList.stream().map(CrmCustomerBase::getCustomerId).toList(), user);
    }

    private void saveBatchChargeUsers(List<CrmChargeUserVo> chargeUserList) {
        if (CollUtil.isNotEmpty(chargeUserList)) {
            List<CrmChargeUser> crmChargeUsers = chargeUserList.stream().map(c -> {
                CrmChargeUser crmChargeUser = new CrmChargeUser();
                BeanUtil.copyProperties(c, crmChargeUser);
                return crmChargeUser;
            }).toList();
            chargeUserService.getBaseMapper().saveChargeUserBatch(crmChargeUsers);
        }
    }

    private <T> int getCount(Map<String, List<List<T>>> dataMap) {
        int count = 0;
        for (Map.Entry<String, List<List<T>>> entry : dataMap.entrySet()) {
            for (List<T> crmCustomerSelfImportVos : entry.getValue()) {
                count += crmCustomerSelfImportVos.size();
            }
        }
        return count;
    }

    public <T> Map<String, List<List<CrmCustomerSelfImportVo>>> convertImportVo(Map<String, List<List<T>>> dataParamMap) {
        Map<String, List<List<CrmCustomerSelfImportVo>>> result = new HashMap<>();
        for (Map.Entry<String, List<List<T>>> entry : dataParamMap.entrySet()) {
            List<List<CrmCustomerSelfImportVo>> crmList = new ArrayList<>();
            for (List<T> importVos : entry.getValue()) {
                List<CrmCustomerSelfImportVo> contactList = new ArrayList<>();
                for (T contactVo : importVos) {
                    CrmCustomerSelfImportVo crmCustomerSelfImportVo = new CrmCustomerSelfImportVo();
                    BeanUtil.copyProperties(contactVo, crmCustomerSelfImportVo);
                    contactList.add(crmCustomerSelfImportVo);
                }
                crmList.add(contactList);
            }
            result.put(entry.getKey(), crmList);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void doImportOpenCustomer(ExcelMergeListener<CrmOpenSelfImportVo> readListener, ExcelImportVo importVo,
                                     ImportProcess importProcess, List<ImportValidatorResult> irList,
                                     SecurityUserInfo user,
                                     Map<String, String> importMessageMap) {
        // 校验必填项
        checkRequired(readListener, irList, importMessageMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        Map<String, List<List<CrmOpenSelfImportVo>>> openDataMap = ExcelImportUtil.buildMergeMapData(importVo, readListener,
                CrmOpenSelfImportVo::getCustomerName);
        int count = getCount(openDataMap);
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), count));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        // 转换Vo
        Map<String, List<List<CrmCustomerSelfImportVo>>> dataMap = convertImportVo(openDataMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 查询用户信息
        List<String> names = new ArrayList<>(dataMap.keySet());
        List<CrmCustomerBaseImportVo> dbCustomers = getCustomerImportData(names, user, CustomerStatusEnum.PUBLIC, true);
        dataMap = alignCustomerNames(dataMap, dbCustomers);
        Map<Long, CrmCustomerBaseImportVo> dbCustomerMap = dbCustomers.stream()
                .collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerId, Function.identity(), (oldData, newData) -> newData));
        importProcess.setProcessWithResult(8, irList);
        importProgressService.setProgress(importProcess);
        // 校验信息并组装数据
        List<CrmCustomerSelfImportVo> insertDataList = new ArrayList<>();
        List<CrmCustomerSelfImportVo> updateDataList = new ArrayList<>();
        validAndOpenDataMapHandler(dataMap, dbCustomers, irList, importProcess, user, insertDataList, updateDataList, importMessageMap);
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 新增客户信息
        selfService.saveCustomerBatch(importProcess, irList, user, insertDataList, CustomerStatusEnum.PUBLIC);
        // 修改客户信息
        List<String> insertDataNames = insertDataList.stream().map(CrmCustomerSelfImportVo::getCustomerName).distinct().collect(Collectors.toList());
        List<CrmCustomerBaseImportVo> insertCustomers = getCustomerImportData(insertDataNames, user, CustomerStatusEnum.PUBLIC, false);
        if (CollUtil.isNotEmpty(insertCustomers)) {
            dbCustomerMap.putAll(insertCustomers.stream().collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerId, Function.identity(), (old, newData) -> newData)));
        }
        updateCustomerBatch(importProcess, irList, user, dbCustomerMap, updateDataList, CustomerStatusEnum.PUBLIC);
        // 增加导入记录
        saveOperationRecord(importProcess, irList, user, insertDataList, updateDataList, count);
        // 更新档案完善率
        updateCustomerOtherInfo(importProcess, irList, insertDataList, updateDataList);
        irList.add(ImportValidatorResult.success(importMessageMap.get(ImportConstants.SUCCESS)));
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    private void addResult(List<ImportValidatorResult> irList, Map<Integer, List<String>> otherWarnMessageMap, Map<Integer, List<String>> otherErrorMessageMap) {
        if (CollUtil.isNotEmpty(otherWarnMessageMap) || CollUtil.isNotEmpty(otherErrorMessageMap)) {
            Map<Integer, List<ImportValidatorResult>> irMap = new HashMap<>();
            if (CollUtil.isNotEmpty(irList)) {
                irMap = irList.stream().filter(i -> Objects.nonNull(i.getRowNumber())).collect(Collectors.groupingBy(ImportValidatorResult::getRowNumber));
            }
            for (Map.Entry<Integer, List<String>> entry : otherWarnMessageMap.entrySet()) {
                Integer rowNumber = entry.getKey();
                List<String> warnMessageList = entry.getValue();
                if (irMap.containsKey(rowNumber)) {
                    List<ImportValidatorResult> list = irMap.get(rowNumber);
                    list.get(0).getResults().addAll(warnMessageList.stream().map(w -> new ImportResult(w, ImportResultTypeEnum.WARN.getValue())).toList());
                } else {
                    ImportValidatorResult result = new ImportValidatorResult(warnMessageList.stream()
                            .map(w -> new ImportResult(w, ImportResultTypeEnum.WARN.getValue())).toList(),
                            ImportResultTypeEnum.WARN.getValue());
                    result.setRowNumber(rowNumber);
                    irList.add(result);
                }
            }
            for (Map.Entry<Integer, List<String>> entry : otherErrorMessageMap.entrySet()) {
                Integer rowNumber = entry.getKey();
                List<String> errorMessageList = entry.getValue();
                if (irMap.containsKey(rowNumber)) {
                    List<ImportValidatorResult> list = irMap.get(rowNumber);
                    list.get(0).getResults().addAll(errorMessageList.stream().map(w -> new ImportResult(w, ImportResultTypeEnum.ERROR.getValue())).toList());
                } else {
                    ImportValidatorResult result = new ImportValidatorResult(errorMessageList.stream()
                            .map(w -> new ImportResult(w, ImportResultTypeEnum.ERROR.getValue())).toList(),
                            ImportResultTypeEnum.ERROR.getValue());
                    result.setRowNumber(rowNumber);
                    irList.add(result);
                }
            }
        }
    }

    private void validAndPrivateDataMapHandler(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap, List<CrmCustomerBaseImportVo> allCustomers,
                                               List<ImportValidatorResult> irList, ImportProcess importProcess, SecurityUserInfo user,
                                               List<CrmCustomerSelfImportVo> insertDataList, List<CrmCustomerSelfImportVo> updateDataList, Map<String, String> importMessageMap) {
        Map<Integer, List<String>> errorMessageMap = new HashMap<>();
        Map<Integer, List<String>> warnMessageMap = new HashMap<>();
        // 校验Excel客户名称一致编码不一致的数据
        validateParamCustomer(dataParamMap, warnMessageMap);
        // 需要获取已经存在的客户信息
        List<String> existsCustomerNames = allCustomers.stream().map(CrmCustomerBaseImportVo::getCustomerName).toList();
        // 判断excel中与数据库名称一样，但数据编码不一样的数据
        dbCustomerNameExists(dataParamMap, warnMessageMap, allCustomers, existsCustomerNames);
        Map<String, CrmCustomerBaseImportVo> existsCustomerIdMap = allCustomers.stream()
                .collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerName, Function.identity(), (oldValue, newValue) -> newValue));
        // 数据填充以及数据校验
        setMessageAndDefaultValue(dataParamMap, existsCustomerNames, irList, importProcess, user, errorMessageMap, warnMessageMap, importMessageMap);
        // 判断是否有错误信息
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 设置客户id，并且将新增和修改的客户分开
        Map<Boolean, List<List<CrmCustomerSelfImportVo>>> partitionNoExistsData = partitionNoExistsData(dataParamMap, existsCustomerIdMap);
        List<List<CrmCustomerSelfImportVo>> insertBatch = partitionNoExistsData.get(Boolean.TRUE);
        List<List<CrmCustomerSelfImportVo>> updateBatch = partitionNoExistsData.get(Boolean.FALSE);
        // 获取需要判断库容的修改客户数据
        Map<Integer, List<String>> otherErrorMessageMap = new HashMap<>();
        Map<Integer, List<String>> otherWarnMessageMap = new HashMap<>();
        List<List<CrmCustomerSelfImportVo>> needAllotBatch = getStorageCapacityUpdateData(updateBatch, allCustomers, otherWarnMessageMap);
        // 库容校验
        List<List<CrmCustomerSelfImportVo>> needCheckStorageCapacity = new ArrayList<>(insertBatch);
        needCheckStorageCapacity.addAll(needAllotBatch);
        checkChargeUserThreshold(needCheckStorageCapacity, user, otherErrorMessageMap);
        // 判断名称不存在，但是数据编码一样的数据
        List<String> existCodes = getExistCodeList(insertBatch, user);
        dbCustomerCodeExists(insertBatch, existCodes, otherErrorMessageMap, user);
        addResult(irList, otherWarnMessageMap, otherErrorMessageMap);
        importProcess.setProcessWithResult(30, irList);
        importProgressService.setProgress(importProcess);
        // 判断是否有错误信息
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 新增的数据
        insertDataList.addAll(assembleCustomerContactData(insertBatch, user, CustomerStatusEnum.NORMAL));
        // 更新的数据
        updateDataList.addAll(assembleCustomerContactData(updateBatch, user, null));
    }

    private void checkOldChargeUser(List<List<CrmCustomerSelfImportVo>> updateBatch, List<CrmCustomerBaseImportVo> existsCustomer,
                                    Map<Integer, List<String>> warnMessageMap) {
        Map<String, CrmCustomerBaseImportVo> existsCustomerMap = existsCustomer.stream().collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerName, Function.identity(), (v1, v2) -> v1));
        for (List<CrmCustomerSelfImportVo> batch : updateBatch) {
            CrmCustomerSelfImportVo crmCustomerSelfImportVo = batch.get(0);
            if (existsCustomerMap.containsKey(crmCustomerSelfImportVo.getCustomerName())) {
                // 获取数据库中的分管人
                CrmCustomerBaseImportVo customerListVo = existsCustomerMap.get(crmCustomerSelfImportVo.getCustomerName());
                CustomerStatusEnum customerStatusEnum = CustomerStatusEnum.getEnumByValue(customerListVo.getCustomerStatus());
                for (CrmCustomerSelfImportVo customerSelfImportVo : batch) {
                    CrmChargeUser oldChargeUser = customerSelfImportVo.getOldChargeUser();
                    if (Objects.nonNull(oldChargeUser)) {
                        switch (customerStatusEnum) {
                            case NORMAL:
                                List<CrmChargeUserVo> dbChargeUserVos = customerListVo.getCrmChargeUserList();
                                String dbChargeUserStr = "";
                                if (CollUtil.isNotEmpty(dbChargeUserVos)) {
                                    dbChargeUserStr = dbChargeUserVos.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(","));
                                }
                                addMessageMap(warnMessageMap, "客户已存在分管人（" + dbChargeUserStr + "），如需将客户移入公海，请导入后使用客户修改功能清除当前分管人", customerSelfImportVo.getRowIndex());
                                break;
                            case PUBLIC:
                                CrmChargeUser dbOldChargeUser = customerListVo.getOldChargeUser();
                                String dbOldChargeUserStr = "";
                                if (Objects.nonNull(dbOldChargeUser)) {
                                    dbOldChargeUserStr += dbOldChargeUser.getUserName();
                                }
                                addMessageMap(warnMessageMap, "客户在公海已存在原分管人（" + dbOldChargeUserStr + "），如需更改，请在公海客户下进行修改", customerSelfImportVo.getRowIndex());
                                break;
                            case CUSTOMER_POOL:
                                addMessageMap(warnMessageMap, "客户已被设置为黑名单，如需变更原分管人及所属部门，请将客户移入公海后进行修改", customerSelfImportVo.getRowIndex());
                                break;
                            case BLACK_LIST:
                                addMessageMap(warnMessageMap, "客户已被设置为静默客户，如需变更原分管人及所属部门，请将客户移入公海后进行修改", customerSelfImportVo.getRowIndex());
                                break;
                            default:
                                break;
                        }
                    }
                }
            }
        }
    }

    private List<List<CrmCustomerSelfImportVo>> getStorageCapacityUpdateData(List<List<CrmCustomerSelfImportVo>> updateBatch,
                                                                             List<CrmCustomerBaseImportVo> existsCustomer,
                                                                             Map<Integer, List<String>> warnMessageMap) {
        List<List<CrmCustomerSelfImportVo>> needAllotBatch = new ArrayList<>();
        Map<String, CrmCustomerBaseImportVo> existsCustomerMap = existsCustomer.stream().collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerName, Function.identity(), (v1, v2) -> v1));
        for (List<CrmCustomerSelfImportVo> batch : updateBatch) {
            CrmCustomerSelfImportVo crmCustomerSelfImportVo = batch.get(0);
            if (existsCustomerMap.containsKey(crmCustomerSelfImportVo.getCustomerName())) {
                // 获取导入的分管人
                Set<Long> allChargeUsers = new HashSet<>();
                // 获取数据库中的分管人
                CrmCustomerBaseImportVo customerListVo = existsCustomerMap.get(crmCustomerSelfImportVo.getCustomerName());
                CustomerStatusEnum customerStatusEnum = CustomerStatusEnum.getEnumByValue(customerListVo.getCustomerStatus());
                if (Objects.equals(customerStatusEnum, CustomerStatusEnum.PUBLIC)) {
                    batch.forEach(c -> c.setIsNeedAllot(true));
                    needAllotBatch.add(batch);
                    continue;
                }
                List<CrmChargeUserVo> dbChargeUserVos = customerListVo.getCrmChargeUserList();
                Set<Long> dbChargeUsers = new HashSet<>();
                String dbChargeUserStr = "";
                if (CollUtil.isNotEmpty(dbChargeUserVos)) {
                    dbChargeUsers = dbChargeUserVos.stream().map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
                    dbChargeUserStr = dbChargeUserVos.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(","));
                }
                for (CrmCustomerSelfImportVo customerSelfImportVo : batch) {
                    List<CrmChargeUserVo> chargeUsers = customerSelfImportVo.getChargeUsers();
                    if (CollUtil.isNotEmpty(chargeUsers)) {
                        allChargeUsers.addAll(chargeUsers.stream().map(CrmChargeUser::getUserId).collect(Collectors.toSet()));
                        if (customerStatusEnum != null) {
                            switch (customerStatusEnum) {
                                case NORMAL:
                                    if (CollUtil.isNotEmpty(CollUtil.disjunction(allChargeUsers, dbChargeUsers))) {
                                        addMessageMap(warnMessageMap, "客户已存在分管人(" + dbChargeUserStr + ")，如需变更分管人，请导入后使用客户交接功能", customerSelfImportVo.getRowIndex());
                                    }
                                    break;
                                case CUSTOMER_POOL:
                                    addMessageMap(warnMessageMap, "客户已被设置为黑名单，如需变更分管人，请将客户移入公海使用分配功能", customerSelfImportVo.getRowIndex());
                                    break;
                                case BLACK_LIST:
                                    addMessageMap(warnMessageMap, "客户已被设置为静默客户，如需变更分管人，请将客户移入公海使用分配功能", customerSelfImportVo.getRowIndex());
                                    break;
                                default:
                                    break;
                            }
                        }
                    }
                }
            }
        }
        return needAllotBatch;
    }

    private Map<String, Long> getEnableUserMap(SecurityUserInfo user) {
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        List<SysUserListVo> users = sysUserService.getBaseMapper().selectUserList(reqVo, user.getOrgId());
        Map<String, Long> userMap = new HashMap<>();
        if (CollUtil.isNotEmpty(users)) {
            userMap.putAll(users.stream().collect(Collectors.toMap(SysUserListVo::getRealName, SysUserListVo::getUserId, (k, v) -> k)));
        }
        return userMap;
    }

    private Map<Boolean, List<List<CrmCustomerSelfImportVo>>> partitionNoExistsData(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap,
                                                                                    Map<String, CrmCustomerBaseImportVo> existsCustomerIdMap) {
        List<List<CrmCustomerSelfImportVo>> insertBatch = new ArrayList<>();
        List<List<CrmCustomerSelfImportVo>> updateBatch = new ArrayList<>();
        Map<String, Long> insertCustomerIdMap = new HashMap<>();
        // 新增的设置客户id，修改的设置存在客户的id
        for (Map.Entry<String, List<List<CrmCustomerSelfImportVo>>> entry : dataParamMap.entrySet()) {
            dealSingleCrm(existsCustomerIdMap, entry, updateBatch, insertCustomerIdMap, insertBatch);
        }
        return Map.of(Boolean.TRUE, insertBatch, Boolean.FALSE, updateBatch);
    }

    private void dealSingleCrm(Map<String, CrmCustomerBaseImportVo> existsCustomerIdMap,
                               Map.Entry<String, List<List<CrmCustomerSelfImportVo>>> entry,
                               List<List<CrmCustomerSelfImportVo>> updateBatch, Map<String, Long> insertCustomerIdMap, List<List<CrmCustomerSelfImportVo>> insertBatch) {
        String customerName = entry.getKey();
        List<List<CrmCustomerSelfImportVo>> value = entry.getValue();
        CrmCustomerBaseImportVo dbCustomerBaseVo = existsCustomerIdMap.get(customerName);
        Long customerId = Objects.nonNull(dbCustomerBaseVo) ? dbCustomerBaseVo.getCustomerId()
                : insertCustomerIdMap.computeIfAbsent(customerName, k -> IdWorker.getId());
        // 先去掉重复的联系方式（客户已有的、本次 Excel 前面行已出现的），再设置默认联系人，
        // 避免默认联系人落在被整条去掉的联系人上
        ContactWaySeen seen = new ContactWaySeen(dbCustomerBaseVo);
        for (List<CrmCustomerSelfImportVo> crm : value) {
            for (CrmCustomerSelfImportVo c : crm) {
                setImportCustomerId(c, customerId, Objects.isNull(dbCustomerBaseVo));
                dealRepeatContactWay(c, seen);
            }
        }
        // excel中是否已有默认联系人
        boolean isExcelDefault = value.stream().flatMap(Collection::stream)
                .filter(v -> CollUtil.isNotEmpty(v.getContactImportVos()))
                .flatMap(v -> v.getContactImportVos().stream().map(CrmCustomerContactSelfImportVo::getIsDefault))
                .anyMatch(c -> DefaultStatusEnum.THE_DEFAULT.getKey().equals(c));
        // 是否已经设置过默认联系人
        boolean isSetDefault = false;
        for (int i = 0; i < value.size(); i++) {
            List<CrmCustomerSelfImportVo> crm = value.get(i);
            for (CrmCustomerSelfImportVo c : crm) {
                isSetDefault = Objects.nonNull(dbCustomerBaseVo)
                        ? updateSetDefault(c, dbCustomerBaseVo, isExcelDefault, isSetDefault)
                        : insertSetDefault(c, isExcelDefault, isSetDefault);
            }
            // 新客户：第一组新增，同名的后续行按修改处理（追加联系人）；已有客户：全部按修改处理
            if (Objects.isNull(dbCustomerBaseVo) && i == 0) {
                insertBatch.add(crm);
            } else {
                updateBatch.add(crm);
            }
        }
    }

    private void setImportCustomerId(CrmCustomerSelfImportVo c, Long customerId, boolean isNewCustomer) {
        c.setCustomerId(customerId);
        if (CollUtil.isNotEmpty(c.getChargeUsers())) {
            c.getChargeUsers().forEach(u -> u.setCustomerId(customerId));
        }
        if (Objects.nonNull(c.getOldChargeUser())) {
            c.getOldChargeUser().setCustomerId(customerId);
        }
        if (isNewCustomer && CollUtil.isNotEmpty(c.getDeptRelationVos())) {
            c.getDeptRelationVos().forEach(d -> d.setCustomerId(customerId));
        }
    }

    private boolean insertSetDefault(CrmCustomerSelfImportVo c, boolean isExcelDefault, boolean isSetDefault) {
        if (!checkCustomerContactIsNull(c)) {
            for (CrmCustomerContactSelfImportVo contactImportVo : c.getContactImportVos()) {
                if (setInsertContactDefault(contactImportVo, isExcelDefault, isSetDefault)) {
                    isSetDefault = true;
                }
            }
        }
        return isSetDefault;
    }

    private void validAndOpenDataMapHandler(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap, List<CrmCustomerBaseImportVo> allCustomers,
                                            List<ImportValidatorResult> irList, ImportProcess importProcess, SecurityUserInfo user,
                                            List<CrmCustomerSelfImportVo> insertDataList, List<CrmCustomerSelfImportVo> updateDataList,
                                            Map<String, String> importMessageMap) {
        Map<Integer, List<String>> errorMessageMap = new HashMap<>();
        Map<Integer, List<String>> warnMessageMap = new HashMap<>();
        // 校验Excel客户名称一致编码不一致的数据
        validateParamCustomer(dataParamMap, warnMessageMap);
        // 需要获取已经存在的客户信息
        List<String> existsCustomerNames = allCustomers.stream().map(CrmCustomerBaseImportVo::getCustomerName).toList();
        dbCustomerNameExists(dataParamMap, warnMessageMap, allCustomers, existsCustomerNames);
        Map<String, CrmCustomerBaseImportVo> existsCustomerIdMap = allCustomers.stream()
                .collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerName, Function.identity(), (old, newOne) -> newOne));
        // 数据填充以及数据校验
        setMessageAndDefaultValue(dataParamMap, existsCustomerNames, irList, importProcess, user, errorMessageMap, warnMessageMap, importMessageMap);
        // 判断是否有错误信息
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 设置客户id，并且将新增和修改的客户分开
        Map<Boolean, List<List<CrmCustomerSelfImportVo>>> partitionNoExistsData = partitionNoExistsData(dataParamMap, existsCustomerIdMap);
        List<List<CrmCustomerSelfImportVo>> insertBatch = partitionNoExistsData.get(Boolean.TRUE);
        List<List<CrmCustomerSelfImportVo>> updateBatch = partitionNoExistsData.get(Boolean.FALSE);
        Map<Integer, List<String>> otherErrorMessageMap = new HashMap<>();
        Map<Integer, List<String>> otherWarnMessageMap = new HashMap<>();
        // 公海数据原分管人校验
        checkOldChargeUser(updateBatch, allCustomers, warnMessageMap);
        //编码重复查询
        List<String> existCodes = getExistCodeList(insertBatch, user);
        dbCustomerCodeExists(insertBatch, existCodes, otherErrorMessageMap, user);
        addResult(irList, otherWarnMessageMap, otherErrorMessageMap);
        importProcess.setProcessWithResult(30, irList);
        importProgressService.setProgress(importProcess);
        // 判断是否有错误信息
        checkContainErrorResult(importProcess, irList, importMessageMap);
        // 新增的数据
        insertDataList.addAll(assembleCustomerContactData(insertBatch, user, CustomerStatusEnum.PUBLIC));
        // 更新的数据
        updateDataList.addAll(assembleCustomerContactData(updateBatch, user, null));
    }

    private boolean updateSetDefault(CrmCustomerSelfImportVo c, CrmCustomerBaseImportVo dbCustomerBaseVo, boolean isExcelDefault, boolean isSetDefault) {
        if (!checkCustomerContactIsNull(c)) {
            for (CrmCustomerContactSelfImportVo contactImportVo : c.getContactImportVos()) {
                if (setUpdateContactDefault(contactImportVo, dbCustomerBaseVo, isExcelDefault, isSetDefault)) {
                    isSetDefault = true;
                }
            }
        }
        return isSetDefault;
    }

    private boolean setUpdateContactDefault(CrmCustomerContactSelfImportVo contactImportVo, CrmCustomerBaseImportVo dbCustomerBaseVo,
                                            boolean isExcelDefault, boolean isSetDefault) {
        List<SysContactVo> sysContactList = dbCustomerBaseVo.getSysContactList();
        boolean isDbDefault = false;
        if (CollUtil.isNotEmpty(sysContactList)) {
            isDbDefault = sysContactList.stream().map(SysContactVo::getIsDefault).filter(Objects::nonNull)
                    .anyMatch(c -> c.equals(DefaultStatusEnum.THE_DEFAULT.getKey()));
        }
        if (isDbDefault) {
            contactImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
            return true;
        }
        if (isSetDefault) {
            contactImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
            return true;
        }
        if (isExcelDefault) {
            return contactImportVo.getIsDefault().equals(DefaultStatusEnum.THE_DEFAULT.getKey());
        } else {
            contactImportVo.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
            return true;
        }
    }

    private boolean setInsertContactDefault(CrmCustomerContactSelfImportVo contactImportVo, boolean isExcelDefault, boolean isSetDefault) {
        if (isSetDefault) {
            contactImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
            return true;
        }
        if (isExcelDefault) {
            return contactImportVo.getIsDefault().equals(DefaultStatusEnum.THE_DEFAULT.getKey());
        } else {
            contactImportVo.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
            return true;
        }
    }

    /**
     * 去掉同一客户重复的联系方式：客户已有联系人里有的、本次 Excel 前面行已出现的邮箱和电话不再添加；
     * 一个联系人的联系方式全部重复时，整条联系人不再新增。
     *
     * @param c    导入行
     * @param seen 同一客户已出现过的联系方式
     */
    static void dealRepeatContactWay(CrmCustomerSelfImportVo c, ContactWaySeen seen) {
        if (checkCustomerContactIsNull(c) || CollUtil.isEmpty(c.getContactImportVos())) {
            return;
        }
        c.getContactImportVos().removeIf(contact -> {
            boolean hadContactWay = hasContactWay(contact);
            contact.setCommonMail(seen.firstMail(contact.getCommonMail()));
            contact.setAlternativeMail(seen.firstMail(contact.getAlternativeMail()));
            contact.setPhone(seen.firstPhone(contact.getPhone()));
            contact.setCellphone(seen.firstPhone(contact.getCellphone()));
            return hadContactWay && !hasContactWay(contact);
        });
    }

    private static boolean hasContactWay(CrmCustomerContactSelfImportVo contact) {
        return CharSequenceUtil.isNotBlank(contact.getCommonMail()) || CharSequenceUtil.isNotBlank(contact.getAlternativeMail())
                || CharSequenceUtil.isNotBlank(contact.getPhone()) || CharSequenceUtil.isNotBlank(contact.getCellphone());
    }

    /**
     * 同一客户已出现过的联系方式：客户已有联系人的邮箱、电话，加上本次 Excel 中前面行的邮箱、电话。
     * 邮箱忽略大小写比较，电话去掉空格、括号、加号和横线后比较。
     */
    static final class ContactWaySeen {

        private final Set<String> mails = new HashSet<>();
        private final Set<String> phones = new HashSet<>();

        ContactWaySeen(CrmCustomerBaseImportVo dbCustomer) {
            if (Objects.isNull(dbCustomer) || CollUtil.isEmpty(dbCustomer.getSysContactList())) {
                return;
            }
            for (SysContactVo contact : dbCustomer.getSysContactList()) {
                firstMail(contact.getCommonMail());
                firstMail(contact.getAlternativeMail());
                if (CollUtil.isEmpty(contact.getContactTypeList())) {
                    continue;
                }
                contact.getContactTypeList().stream()
                        .filter(v -> ContactTypeCodeConstants.PHONE_TYPE.contains(v.getContactTypeCode()))
                        .forEach(v -> firstPhone(v.getValue()));
            }
        }

        /**
         * 邮箱第一次出现时原样返回并记下；已出现过返回 null
         *
         * @param mail 邮箱
         * @return 邮箱或 null
         */
        String firstMail(String mail) {
            if (CharSequenceUtil.isBlank(mail)) {
                return mail;
            }
            return mails.add(mail.trim().toLowerCase(Locale.ROOT)) ? mail : null;
        }

        /**
         * 电话第一次出现时原样返回并记下；已出现过返回 null
         *
         * @param phone 电话
         * @return 电话或 null
         */
        String firstPhone(String phone) {
            String key = SysContactService.cleanContactPhone(phone);
            if (CharSequenceUtil.isBlank(key)) {
                return phone;
            }
            return phones.add(key) ? phone : null;
        }
    }

    private void setMessageAndDefaultValue(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap, List<String> existsCustomerNames,
                                           List<ImportValidatorResult> irList, ImportProcess importProcess, SecurityUserInfo user,
                                           Map<Integer, List<String>> errorMessageMap, Map<Integer, List<String>> warnMessageMap, Map<String, String> importMessageMap) {
        List<CrmCustomerSelfImportVo> dataList = dataParamMap.entrySet().stream()
                .flatMap(entry -> entry.getValue().stream()).flatMap(Collection::stream)
                .sorted(Comparator.comparing(CrmCustomerSelfImportVo::getRowIndex)).toList();
        //客户类型数据字典
        Map<String, String> customerTypeMap = MapUtil.inverse(DictUtils.selectDictByType(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType()));
        //业务类型数据
        Map<String, Long> businessTypeMap = MapUtil.inverse(auxiliaryService.auxiliaryByOrgMap(AuxiliaryConstants.BUSINESS_TYPE, user.getOrgId()));
        // 获取所有的区域信息
        List<DownInfoListVo> continents = sysGeographicalAreaService.getBaseMapper().getAllContinents();
        // 将区域信息映射为以区域id为key的map,value为区域对象
        Map<Long, DownInfoListVo> continentMap = continents.stream().collect(Collectors.toMap(DownListVo::getId, Function.identity(), (k, v) -> k));
        // 获取所有的国家信息
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();
        // 将国家信息映射为以国家id为key的map,value为国家对象
        Map<Long, SysGeographicalCountry> countryMap = countries.stream().collect(Collectors.toMap(SysGeographicalCountry::getId, Function.identity(), (k, v) -> k));
        // 获取所有的省份信息
        List<SysGeographicalProvince> provinces = sysGeographicalAreaService.getBaseMapper().selectAllProvince();
        // 将省份信息映射为以省份id为key的map,value为省份对象
        Map<Long, SysGeographicalProvince> provinceMap = provinces.stream().collect(Collectors.toMap(SysGeographicalProvince::getId, Function.identity(), (k, v) -> k));
        // 获取所有的城市信息
        List<SysGeographicalArea> citys = sysGeographicalAreaService.getBaseMapper().selectAllCity();
        // 获取客户来源
        Map<String, SysAuxiliaryPageVo> crmSource = auxiliaryService.auxiliarySourceNameMap(user.getOrgId());
        // 性别
        Map<String, String> sexMap = MapUtil.inverse(DictUtils.selectDictByType(DictDataEnum.SYS_USER_SEX.getDictType()));
        // 获取所有的人员
        Map<String, Long> userMap = getEnableUserMap(user);
        // 当前组织的部门信息
        List<SysDept> deptList = sysDeptService.getAllDept(user.getOrgId());
        Map<String, Long> deptMap = deptList.stream().collect(Collectors.toMap(SysDept::getDeptName, SysDept::getDeptId, (k, v) -> k));
        importProcess.setProcessWithResult(10, irList);
        importProgressService.setProgress(importProcess);
        ImportProgressService.RowProgress rowProgress = importProgressService.rowProgress(importProcess, irList, 10, 25, dataList.size());
        // 逐行判断客户是否已存在，用 Set 避免大文件按列表逐个比对
        Set<String> existsCustomerNameSet = new HashSet<>(existsCustomerNames);
        for (CrmCustomerSelfImportVo crmCustomerSelfImportVo : dataList) {
            boolean existsInDb = existsCustomerNameSet.contains(crmCustomerSelfImportVo.getCustomerName());
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(crmCustomerSelfImportVo.getRowIndex());
            List<ImportResult> results = new ArrayList<>();
            List<ImportResult> validate = ValidatorUtil.validate(crmCustomerSelfImportVo);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            // 客户统一社会信用代码
            certificatesNo(crmCustomerSelfImportVo);
            // 成立时间处理
            establishDate(crmCustomerSelfImportVo, results, importMessageMap);
            // 创建时间处理
            createTimeAndContactTime(crmCustomerSelfImportVo, results, importMessageMap);
            // 成交状态
            dealStatus(existsInDb, crmCustomerSelfImportVo, results, importMessageMap);
            // 设置分管人的客户id
            setChargeUserId(crmCustomerSelfImportVo, userMap, user, errorMessageMap);
            // 原分管人
            oldChargeUserCheck(crmCustomerSelfImportVo, userMap, user, errorMessageMap);
            // 部门校验
            departmentCheck(crmCustomerSelfImportVo, deptMap, results, importMessageMap);
            // 国家
            List<ImportResult> importResults = countryAndProvinceHelper(crmCustomerSelfImportVo, continentMap, countries,
                    countryMap, provinces, provinceMap, citys, importMessageMap);
            results.addAll(importResults);
            // 客户等级
            crmCustomerLevel(crmCustomerSelfImportVo, results, importMessageMap);
            // 客户类型
            crmType(customerTypeMap, crmCustomerSelfImportVo, results, importMessageMap);
            // 业务类型
            businessType(businessTypeMap, crmCustomerSelfImportVo, results, importMessageMap);
            // 客户来源
            crmSource(crmSource, crmCustomerSelfImportVo, results, importMessageMap);
            // 关注产品
            crmProduct(crmCustomerSelfImportVo, existsInDb, results, importMessageMap);
            // 创建人
            crmCreator(user, userMap, crmCustomerSelfImportVo, results, importMessageMap);
            //联系人
            contactCheck(crmCustomerSelfImportVo, sexMap, results, importMessageMap);
            addErrorMessage(results, errorMessageMap.get(crmCustomerSelfImportVo.getRowIndex()));
            addWarnMessage(results, warnMessageMap.get(crmCustomerSelfImportVo.getRowIndex()));
            if (CollUtil.isNotEmpty(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
            }
            rowProgress.advance();
        }
    }

    private void certificatesNo(CrmCustomerSelfImportVo crmCustomerSelfImportVo) {
        if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getUsciCode())) {
            crmCustomerSelfImportVo.setCertificatesType(1650672305580019714L);
            crmCustomerSelfImportVo.setCertificatesNo(crmCustomerSelfImportVo.getUsciCode());
        }
    }

    private void addErrorMessage(List<ImportResult> results, List<String> errorMsgList) {
        if (CollUtil.isEmpty(errorMsgList)) {
            return;
        }
        errorMsgList.forEach(errorMsg -> results.add(ImportResult.error(errorMsg)));
    }

    private void addWarnMessage(List<ImportResult> results, List<String> warnMsgList) {
        if (CollUtil.isEmpty(warnMsgList)) {
            return;
        }
        warnMsgList.forEach(warnMsg -> results.add(ImportResult.warn(warnMsg)));
    }

    private List<CrmCustomerSelfImportVo> assembleCustomerContactData(List<List<CrmCustomerSelfImportVo>> insertBatch,
                                                                      SecurityUserInfo user,
                                                                      CustomerStatusEnum customerStatusEnum) {
        List<CrmCustomerSelfImportVo> assembleCrm = new ArrayList<>();
        for (List<CrmCustomerSelfImportVo> batch : insertBatch) {
            // 客户信息
            CrmCustomerSelfImportVo vo = batch.get(0);
            // 联系人信息
            List<CrmCustomerContactSelfImportVo> contactImportBatch = new ArrayList<>();
            for (CrmCustomerSelfImportVo crmCustomerSelfImportVo : batch) {
                if (CollUtil.isNotEmpty(crmCustomerSelfImportVo.getContactImportVos())) {
                    contactImportBatch.addAll(crmCustomerSelfImportVo.getContactImportVos());
                }
            }
            boolean defaultContact = false;
            if (CollUtil.isNotEmpty(contactImportBatch)) {
                for (CrmCustomerContactSelfImportVo contactImportVo : contactImportBatch) {
                    if (!defaultContact && contactImportVo.getIsDefault().equals(DefaultStatusEnum.THE_DEFAULT.getKey())) {
                        defaultContact = true;
                        continue;
                    }
                    contactImportVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
                }
            }
            if (CustomerStatusEnum.PUBLIC.equals(customerStatusEnum)) {
                List<CrmChargeUser> oldChargeUsers = batch.stream().map(CrmCustomerSelfImportVo::getOldChargeUser).filter(Objects::nonNull).toList();
                if (CollUtil.isEmpty(oldChargeUsers)) {
                    vo.setOldChargeUser(buildChargeUser(vo, user.getUserId(), user.getRealName(), true, user));
                }
            }
            vo.setContactImportVos(contactImportBatch);
            assembleCrm.add(vo);
        }
        return assembleCrm;

    }

    private void checkChargeUserThreshold(List<List<CrmCustomerSelfImportVo>> needCheckStorageCapacity,
                                          SecurityUserInfo user, Map<Integer, List<String>> warnMessageMap) {
        // 获取所有客户分管人id
        List<Long> chargeUserIds = needCheckStorageCapacity.stream().flatMap(List::stream)
                .filter(c -> Objects.nonNull(c.getChargeUsers()))
                .flatMap(c -> c.getChargeUsers().stream().map(CrmChargeUser::getUserId)).distinct().toList();
        // 获取已存在客户分管人的库容
        List<CrmUserCustomerThreshold> userThresholdList = storageCapacityService.getUserThresholdList(chargeUserIds);
        Map<Long, CrmUserCustomerThreshold> customerThresholdMap = userThresholdList.stream()
                .collect(Collectors.toMap(CrmUserCustomerThreshold::getUserId, Function.identity(), (v1, v2) -> v1));
        // 获取所有分管人的客户数量
        CrmStorageCapacityCountVo allChargeUserCountVo = new CrmStorageCapacityCountVo(
                user.getOrgId(), Lists.newArrayList(customerThresholdMap.keySet()),
                null, null);
        List<CrmStorageCapacityCountRespVo> allChargeUserCountRespList = storageCapacityService.getCrmStorageCapacity(allChargeUserCountVo);
        Map<Long, Integer> allChargeUserCountRespMap = allChargeUserCountRespList.stream()
                .collect(Collectors.toMap(CrmStorageCapacityCountRespVo::getUserId, CrmStorageCapacityCountRespVo::getCount, (k, v) -> k));
        // 获取所有分管人已成交的客户数量
        CrmStorageCapacityCountVo allDealChargeUserCountVo = new CrmStorageCapacityCountVo(
                user.getOrgId(), Lists.newArrayList(customerThresholdMap.keySet()),
                CustomerDealStatusEnum.CLOSED.getDealStatus(), null);
        List<CrmStorageCapacityCountRespVo> dealChargeUserCountRespList = storageCapacityService.getCrmStorageCapacity(allDealChargeUserCountVo);
        Map<Long, Integer> dealChargeUserCountRespMap = dealChargeUserCountRespList.stream()
                .collect(Collectors.toMap(CrmStorageCapacityCountRespVo::getUserId, CrmStorageCapacityCountRespVo::getCount, (k, v) -> k));
        // 获取所有分管人未成交的客户数量
        CrmStorageCapacityCountVo allUnDealChargeUserCountVo = new CrmStorageCapacityCountVo(
                user.getOrgId(), Lists.newArrayList(customerThresholdMap.keySet()),
                CustomerDealStatusEnum.UNSETTLED.getDealStatus(), null);
        List<CrmStorageCapacityCountRespVo> unDealChargeUserCountRespList = storageCapacityService.getCrmStorageCapacity(allUnDealChargeUserCountVo);
        Map<Long, Integer> unDealChargeUserCountRespMap = unDealChargeUserCountRespList.stream()
                .collect(Collectors.toMap(CrmStorageCapacityCountRespVo::getUserId, CrmStorageCapacityCountRespVo::getCount, (k, v) -> k));

        Map<Long, Set<String>> chargeUserCustomerMap = new HashMap<>();
        Map<Long, Set<String>> chargeUserDealCustomerMap = new HashMap<>();
        Map<Long, Set<String>> chargeUserUnDealCustomerMap = new HashMap<>();
        for (List<CrmCustomerSelfImportVo> crmCustomerSelfImportVos : needCheckStorageCapacity) {
            CrmCustomerSelfImportVo crmCustomerSelfImportVo = crmCustomerSelfImportVos.get(0);
            if (CollUtil.isEmpty(crmCustomerSelfImportVo.getChargeUsers())) {
                continue;
            }
            for (CrmChargeUser chargeUser : crmCustomerSelfImportVo.getChargeUsers()) {
                Long chargeUserId = chargeUser.getUserId();
                // 全部
                if (customerThresholdMap.containsKey(chargeUserId) && Objects.nonNull(customerThresholdMap.get(chargeUserId).getCustomerFilingThreshold())) {
                    Integer customerFilingThreshold = customerThresholdMap.get(chargeUserId).getCustomerFilingThreshold();
                    Integer dbCount = allChargeUserCountRespMap.getOrDefault(chargeUserId, 0);
                    String warnMessage = "分管人【" + chargeUser.getUserName() + "】总库容已超出";
                    if (chargeUserCustomerMap.containsKey(chargeUserId)) {
                        Set<String> customerList = chargeUserCustomerMap.get(chargeUserId);
                        chargeUserCustomerMap.get(chargeUserId).add(crmCustomerSelfImportVo.getCustomerName());
                        compareThresholdCount(crmCustomerSelfImportVo, customerFilingThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    } else {
                        chargeUserCustomerMap.put(chargeUser.getUserId(), Sets.newHashSet(crmCustomerSelfImportVo.getCustomerName()));
                        Set<String> customerList = chargeUserCustomerMap.get(chargeUserId);
                        compareThresholdCount(crmCustomerSelfImportVo, customerFilingThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    }
                }
                // 已成交
                if (CharSequenceUtil.isNotEmpty(crmCustomerSelfImportVo.getDealStatus()) &&
                        crmCustomerSelfImportVo.getDealStatus().equals(CustomerDealStatusEnum.CLOSED.getDealStatus()) &&
                        customerThresholdMap.containsKey(chargeUserId) &&
                        Objects.nonNull(customerThresholdMap.get(chargeUserId).getTransactionCustomerThreshold())) {
                    Integer transactionCustomerThreshold = customerThresholdMap.get(chargeUserId).getTransactionCustomerThreshold();
                    Integer dbCount = dealChargeUserCountRespMap.getOrDefault(chargeUserId, 0);
                    String warnMessage = "分管人【" + chargeUser.getUserName() + "】成交库容已超出";
                    if (chargeUserDealCustomerMap.containsKey(chargeUserId)) {
                        Set<String> customerList = chargeUserDealCustomerMap.get(chargeUserId);
                        customerList.add(crmCustomerSelfImportVo.getCustomerName());
                        compareThresholdCount(crmCustomerSelfImportVo, transactionCustomerThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    } else {
                        chargeUserDealCustomerMap.put(chargeUser.getUserId(), Sets.newHashSet(crmCustomerSelfImportVo.getCustomerName()));
                        Set<String> customerList = chargeUserDealCustomerMap.get(chargeUserId);
                        compareThresholdCount(crmCustomerSelfImportVo, transactionCustomerThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    }
                }
                // 未成交
                if ((CharSequenceUtil.isEmpty(crmCustomerSelfImportVo.getDealStatus()) ||
                        crmCustomerSelfImportVo.getDealStatus().equals(CustomerDealStatusEnum.UNSETTLED.getDealStatus())) &&
                        customerThresholdMap.containsKey(chargeUserId) &&
                        Objects.nonNull(customerThresholdMap.get(chargeUserId).getUncompletedCustomerThreshold())) {
                    Integer uncompletedCustomerThreshold = customerThresholdMap.get(chargeUserId).getUncompletedCustomerThreshold();
                    Integer dbCount = unDealChargeUserCountRespMap.getOrDefault(chargeUserId, 0);
                    String warnMessage = "分管人【" + chargeUser.getUserName() + "】未成交库容已超出";
                    if (chargeUserUnDealCustomerMap.containsKey(chargeUser.getUserId())) {
                        Set<String> customerList = chargeUserUnDealCustomerMap.get(chargeUserId);
                        customerList.add(crmCustomerSelfImportVo.getCustomerName());
                        compareThresholdCount(crmCustomerSelfImportVo, uncompletedCustomerThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    } else {
                        chargeUserUnDealCustomerMap.put(chargeUser.getUserId(), Sets.newHashSet(crmCustomerSelfImportVo.getCustomerName()));
                        Set<String> customerList = chargeUserUnDealCustomerMap.get(chargeUserId);
                        compareThresholdCount(crmCustomerSelfImportVo, uncompletedCustomerThreshold, dbCount, customerList, warnMessage, warnMessageMap);
                    }
                }
            }
        }
    }

    private void compareThresholdCount(CrmCustomerSelfImportVo crmCustomerSelfImportVo, Integer transactionCustomerThreshold,
                                       Integer dbCount, Set<String> customerList,
                                       String warnMessage, Map<Integer, List<String>> warnMessageMap) {
        if (transactionCustomerThreshold < customerList.size() + dbCount) {
            addMessageMap(warnMessageMap, warnMessage, crmCustomerSelfImportVo.getRowIndex());
        }
    }

    private void dbCustomerCodeExists(List<List<CrmCustomerSelfImportVo>> insertBatch, List<String> existCodes, Map<Integer, List<String>> errorMessageMap, SecurityUserInfo user) {
        if (CollUtil.isEmpty(insertBatch)) {
            return;
        }
        Map<Boolean, List<CrmCustomerSelfImportVo>> listMap = insertBatch.stream().flatMap(Collection::stream)
                .collect(Collectors.partitioningBy(v -> CharSequenceUtil.isBlank(v.getCustomerCode())));
        List<CrmCustomerSelfImportVo> withOutCodeSpuList = listMap.get(Boolean.TRUE);
        List<CrmCustomerSelfImportVo> withCodeSpuList = listMap.get(Boolean.FALSE);
        if (CollUtil.isNotEmpty(withOutCodeSpuList)) {
            // 填充客户编码
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (CrmCustomerSelfImportVo customerBase : withOutCodeSpuList) {
                Long customerId = customerBase.getCustomerId();
                if (billIds.contains(customerId)) {
                    continue;
                }
                billIds.add(customerId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(customerId);
                billIdAndBillCodes.add(bill);
            }
            BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.CUSTOMER_PROFILES, BizSourceBillTypeEnum.CUSTOMER,
                    user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
            try {
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                for (CrmCustomerSelfImportVo customerBase : withOutCodeSpuList) {
                    customerBase.setCustomerCode(billCodeMap.get(customerBase.getCustomerId()));
                }
            } catch (Exception e) {
                log.error("批量生成编码失败", e);
                addMessageMap(errorMessageMap, ExceptionUtil.getRootCause(e).getMessage(), 4);
            }
        }
        withCodeSpuList.addAll(withOutCodeSpuList);
        withCodeSpuList.stream().filter(crm -> existCodes.contains(crm.getCustomerCode()))
                .forEach(crm -> addMessageMap(errorMessageMap, "已存在编码" + crm.getCustomerCode() + "，请在冲突查询查询客户", crm.getRowIndex()));
    }

    private void dbCustomerNameExists(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap, Map<Integer, List<String>> warnMessageMap,
                                      List<CrmCustomerBaseImportVo> existsCustomer, List<String> existsCustomerName) {
        if (CollUtil.isEmpty(existsCustomer) || CollUtil.isEmpty(existsCustomerName)) {
            return;
        }
        Map<String, String> customerNameCodeMap = existsCustomer.stream()
                .collect(Collectors.toMap(CrmCustomerBaseImportVo::getCustomerName, CrmCustomerBaseImportVo::getCustomerCode, (v1, v2) -> v1));
        // 判断数据库中存在的数据是否和传入的数据中的编码一致
        dataParamMap.entrySet().stream().filter(e -> existsCustomerName.contains(e.getKey())).forEach(entry -> {
            String dbCustomerName = customerNameCodeMap.get(entry.getKey());
            for (List<CrmCustomerSelfImportVo> crmCustomerSelfImportVos : entry.getValue()) {
                String customerCode = crmCustomerSelfImportVos.get(0).getCustomerCode();
                if (CharSequenceUtil.isNotEmpty(customerCode) && !CharSequenceUtil.equals(customerCode, dbCustomerName)) {
                    String message = "客户名称：" + entry.getKey() + "，和已有数据库编码不一致";
                    entry.getValue().stream().flatMap(Collection::stream).forEach(crm -> addMessageMap(warnMessageMap, message, crm.getRowIndex()));
                }
            }
        });
    }

    private void addMessageMap(Map<Integer, List<String>> importMessageMap, String message, Integer rowIndex) {
        List<String> msgList = importMessageMap.get(rowIndex);
        if (Objects.isNull(msgList)) {
            msgList = new ArrayList<>();
        }
        msgList.add(message);
        importMessageMap.put(rowIndex, msgList);
    }

    private void validateParamCustomer(Map<String, List<List<CrmCustomerSelfImportVo>>> dataParamMap, Map<Integer, List<String>> warnMessageMap) {
        // 名称比对
        dataParamMap.forEach((key, value) -> {
            long count = value.stream().flatMap(Collection::stream).toList().stream().map(CrmCustomerSelfImportVo::getCustomerCode)
                    .distinct().count();
            if (count > 1) {
                String rowIndex = value.stream().flatMap(Collection::stream).toList().stream()
                        .map(crmCustomerSelfImportVo -> String.valueOf(crmCustomerSelfImportVo.getRowIndex()))
                        .collect(Collectors.joining(StringPool.COMMA));
                String message = "第" + rowIndex + "行客户名称：" + key + "，编码不一致";
                value.stream().flatMap(Collection::stream).forEach(crm -> addMessageMap(warnMessageMap, message, crm.getRowIndex()));
            }
        });
    }

    private List<String> getExistCodeList(List<List<CrmCustomerSelfImportVo>> dataList, SecurityUserInfo user) {
        List<String> codes = dataList.stream().flatMap(Collection::stream).map(CrmCustomerSelfImportVo::getCustomerCode)
                .filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(codes)) {
            return new ArrayList<>();
        }
        List<CrmCustomerBase> crmCustomerBases = baseService.getBaseMapper().selectCrmListByCustomerCode(codes, user.getOrgId());
        return crmCustomerBases.stream().map(CrmCustomerBase::getCustomerCode).toList();
    }

    private void crmCustomerLevel(CrmCustomerSelfImportVo crmCustomerSelfImportVo, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(crmCustomerSelfImportVo.getCustomerLevelName())) {
            Integer valueByLevel = CustomerLevelEnum.getValueByLevel(crmCustomerSelfImportVo.getCustomerLevelName());
            if (Objects.isNull(valueByLevel)) {
                crmCustomerSelfImportVo.setCustomerLevel(CustomerLevelEnum.THREE.getValue());
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_LEVEL_NOT_EXIST), crmCustomerSelfImportVo.getCustomerLevelName()));
            } else {
                crmCustomerSelfImportVo.setCustomerLevel(valueByLevel);
            }
        } else {
            crmCustomerSelfImportVo.setCustomerLevel(CustomerLevelEnum.THREE.getValue());
        }
    }

    private void crmProduct(CrmCustomerSelfImportVo crmCustomerSelfImportVo, boolean existsInDb,
                            List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(crmCustomerSelfImportVo.getFocusProduct())) {
            // 已有客户未填写时保留原关注产品，只有新客户才填默认空位
            crmCustomerSelfImportVo.setFocusProduct(existsInDb ? null : EMPTY_FOCUS_PRODUCT);
        } else {
            // 将中文逗号替换为英文逗号,再补齐10个
            String replace = crmCustomerSelfImportVo.getFocusProduct().replace("，", ",");
            List<String> split = CharSequenceUtil.split(replace, ",");
            if (split.size() > 10) {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_FOCUS_PRODUCT_LIMIT)));
                replace = CharSequenceUtil.join(",", split.subList(0, 10));
            } else {
                crmCustomerSelfImportVo.setFocusProduct(replace);
                replace = replace + ",".repeat(Math.max(0, 10 - split.size() + 1));
            }
            crmCustomerSelfImportVo.setFocusProduct(replace);
        }
    }

    private List<ImportResult> countryAndProvinceHelper(CrmCustomerSelfImportVo data, Map<Long, DownInfoListVo> continentMap,
                                                        List<SysGeographicalCountry> countries, Map<Long, SysGeographicalCountry> countryMap,
                                                        List<SysGeographicalProvince> provinces, Map<Long, SysGeographicalProvince> provinceMap,
                                                        List<SysGeographicalArea> citys, Map<String, String> importMessageMap) {
        List<ImportResult> results = new ArrayList<>();
        if (CharSequenceUtil.isNotBlank(data.getCountryName())) {
            Optional<SysGeographicalCountry> countryOptional = countries.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                    && (data.getCountryName().startsWith(r.getCname())
                    || r.getCname().startsWith(data.getCountryName()))).findFirst();
            if (countryOptional.isPresent()) {
                SysGeographicalCountry country = countryOptional.get();
                // 设置data的countryid为匹配的国家id
                data.setCountryId(country.getId());
                // 设置data的countryname为匹配的国家名
                data.setCountryName(country.getCname());
                data.setCountryNameEn(country.getName());
                // 设置data的region为匹配的国家所属的大洲id
                data.setRegion(country.getContinentId());
                DownInfoListVo continentListVo = continentMap.get((long) data.getRegion());
                data.setRegionName(continentListVo.getValue());
                data.setRegionNameEn(continentListVo.getEnName());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_COUNTRY_NOT_EXIST), data.getCountryName()));
            }
        }
        // 从省份信息中找到地区名为data.getRebeeRegionName()的省份对象
        if (CharSequenceUtil.isNotBlank(data.getProvinceName())) {
            Optional<SysGeographicalProvince> provinceOptional = provinces.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                    && (data.getProvinceName().startsWith(r.getCname())
                    || r.getCname().startsWith(data.getProvinceName()))).findFirst();
            // 如果找到了匹配的省份对象
            if (provinceOptional.isPresent()) {
                SysGeographicalProvince province = provinceOptional.get();
                // 设置data的provinceid为匹配的省份id
                data.setProvinceId(province.getId());
                // 设置data的provincename为匹配的省份名
                data.setProvinceName(province.getCname());
                data.setProvinceNameEn(province.getName());
                // 设置data的countryid为匹配的省份所属的国家id
                data.setCountryId(province.getCountryId());
                SysGeographicalCountry country = countryMap.get(province.getCountryId());
                data.setCountryName(country.getCname());
                data.setCountryNameEn(country.getName());
                // 设置data的region为匹配的国家所属的大洲id
                data.setRegion(countryMap.get(province.getCountryId()).getContinentId());
                DownInfoListVo continentListVo = continentMap.get((long) data.getRegion());
                data.setRegionName(continentListVo.getValue());
                data.setRegionNameEn(continentListVo.getEnName());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_PROVINCE_NOT_EXIST), data.getProvinceName()));
            }
        }
        // 从城市信息中找到地区名为data.getRebeeRegionName()的城市对象
        if (CharSequenceUtil.isNotBlank(data.getCityName())) {
            Optional<SysGeographicalArea> cityOptional = citys.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                    && (data.getCityName().startsWith(r.getCname())
                    || r.getCname().startsWith(data.getCityName()))).findFirst();
            // 如果找到了匹配的城市对象
            if (cityOptional.isPresent()) {
                SysGeographicalArea city = cityOptional.get();
                // 设置data的cityid为匹配的城市id
                data.setCityId(city.getId());
                // 设置data的cityname为匹配的城市名
                data.setCityName(city.getCname());
                data.setCityNameEn(city.getName());
                // 设置data的provinceid为匹配的城市所属的省份id
                data.setProvinceId(city.getStateId());
                // 获取匹配的城市所属的省份对象
                SysGeographicalProvince province1 = provinceMap.get(city.getStateId());
                // 设置data的provincename为匹配的省份名
                data.setProvinceName(province1.getCname());
                data.setProvinceNameEn(province1.getName());
                // 设置data的countryid为匹配的省份所属的国家id
                data.setCountryId(province1.getCountryId());
                // 获取匹配的省份所属的国家对象
                SysGeographicalCountry country1 = countryMap.get(province1.getCountryId());
                // 设置data的countryname为匹配的国家名
                data.setCountryName(country1.getCname());
                data.setCountryNameEn(country1.getName());
                // 设置data的region为匹配的国家所属的大洲id
                data.setRegion(country1.getContinentId());
                DownInfoListVo continentListVo = continentMap.get((long) data.getRegion());
                data.setRegionName(continentListVo.getValue());
                data.setRegionNameEn(continentListVo.getEnName());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CITY_NOT_EXIST), data.getCityName()));
            }
        }
        return results;
    }

    private void handlerOpenPool(List<CrmCustomerBase> baseList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(baseList)) {
            return;
        }
        Date releaseDay = new Date();
        List<CrmOpenPool> insertBatch = new ArrayList<>();
        for (CrmCustomerBase crmCustomerBase : baseList) {
            CrmOpenPool openPool = BeanUtil.copyProperties(crmCustomerBase, CrmOpenPool.class);
            openPool.setCreateTime(releaseDay);
            openPool.setId(IdWorker.getId());
            openPool.setCustomerId(crmCustomerBase.getCustomerId());
            openPool.setTenantId(user.getTenantId());
            openPool.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            openPool.setUpdateTime(new Date());
            insertBatch.add(openPool);
        }
        openPoolService.getBaseMapper().insertRecords(insertBatch);
    }

    private void checkContainErrorResult(ImportProcess importProcess, List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream()
                    .filter(i -> ImportResultTypeEnum.ERROR.getValue().equals(i.getState()) && Objects.nonNull(i.getRowNumber()))
                    .toList();
            if (CollUtil.isNotEmpty(validatorResultList)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
                importProcess.setImportResultList(irList);
                importProgressService.setProgress(importProcess);
            }
            throw new ServiceException(CustomerErrorCode.E26711);
        }
    }
}
