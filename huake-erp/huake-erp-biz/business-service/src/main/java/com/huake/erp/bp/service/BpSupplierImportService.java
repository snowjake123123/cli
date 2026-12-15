package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.util.BpRebeeSupplierImportValidUtil;
import com.huake.erp.bp.util.BpSupplierImportValidUtil;
import com.huake.erp.bp.vo.req.BpCategoryVo;
import com.huake.erp.bp.vo.req.BpRebeeSupplierArchivesBaseData;
import com.huake.erp.bp.vo.req.BpSupplierArchivesBaseData;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.ImportProcessTask;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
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
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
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

import static com.huake.erp.model.base.constants.CommonConstants.CONTACT_CODE;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;

/**
 * 供货商导入业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Slf4j
@Service
public class BpSupplierImportService {

    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BpSupplierArchivesDetailsService supplierArchivesDetailsService;
    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private BpCategoryCorrelationService categoryCorrelationService;
    /**
     * 导入供货商基础资料校验服务
     */
    @Resource
    private BpSupplierImportValidUtil importValidUtil;
    /**
     * 业务伙伴导入动态校验公共字段工具类
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    /**
     * 用户信息服务
     */
    @Resource
    private SysUserQueryService userQueryService;

    /**
     * 分类服务
     */
    @Resource
    private BpCategoryService categoryService;
    /**
     * 编码服务
     */
    @Resource
    private BatchGetCodeService batchGetCodeService;
    /**
     * 联系人服务
     */
    @Resource
    private SysContactService contactService;
    /**
     * 导入rebee供货商基础资料校验服务
     */
    @Resource
    private BpRebeeSupplierImportValidUtil rebeeImportValidUtil;
    /**
     * 银行账户服务
     */
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    /**
     * 辅助资料
     */
    @Resource
    private SysAuxiliaryService auxiliaryService;
    /**
     * 导入批次服务
     */
    @Resource
    private BizImportBatchService importBatchService;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    TransactionDefinition transactionDefinition;
    TransactionStatus transactionStatus = null;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;

    private static void checkUniqueness(BpSupplierArchivesBaseData i,
                                        List<ImportResult> results,
                                        ImportValidatorResult importValidatorResult,
                                        Map<String, BpSupplierArchivesBaseData> uniquenessMap,
                                        Map<String, String> importMessageMap) { // 新增入参：importMessageMap
        BpSupplierArchivesBaseData baseData = uniquenessMap.get(i.getSupplierName());
        if (Objects.nonNull(baseData)) {
            checkContactRequiredFields(results, importValidatorResult, baseData, importMessageMap); // 传递importMessageMap
            if (baseData.getContactName().equals(i.getContactName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_DATA_DUPLICATE), i.getSupplierName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            if (Objects.nonNull(baseData.getSupplierCode())
                    && !baseData.getSupplierCode().equals(i.getSupplierCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_NAME_SAME_CODE_DIFFERENT), i.getSupplierName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        } else {
            uniquenessMap.put(i.getSupplierName(), i);
        }
    }

    private void writeErrorExcel(SecurityUserInfo user,
                                 MultipartFile file,
                                 ImportProcess importProcess,
                                 ByteArrayOutputStream bos) {
        if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                && ImportResult.containErrorResult(r.getResults()))) {
            importProcess.setIsNeedErrorFile(Boolean.TRUE);
            importProcess.setErrorExcelFileName(file.getOriginalFilename());
            importProcess.setHeadRowIndex(2);
            importProgressService.setProgress(importProcess);
            try {
                excelExportUtil.writeErrorExcel1(23, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                importProcess.setProgress(75.0);
                importProgressService.setProgress(importProcess);
            } catch (IOException ex) {
                throw new ServiceException(BpErrorCode.E40035, ex.getMessage());
            }
        }
    }

    /**
     * 供货商导入涉及的表字段中文名映射，用于数据库层异常回显具体字段
     */
    private static final Map<String, String> DB_COLUMN_CN_NAME_MAP = Map.ofEntries(
            Map.entry("supplier_code", "供货商编码"),
            Map.entry("supplier_name", "供货商名称"),
            Map.entry("supplier_short_name", "供货商简称"),
            Map.entry("supplier_level", "供货商等级"),
            Map.entry("supplier_website", "公司网址"),
            Map.entry("company_type", "公司类型"),
            Map.entry("operate_type", "经营类型"),
            Map.entry("taxpayer_certification", "纳税人资格"),
            Map.entry("staff_size", "员工规模"),
            Map.entry("main_product", "主营产品"),
            Map.entry("supplier_type", "供货商类型"),
            Map.entry("status", "状态"),
            Map.entry("data_source", "数据来源"),
            Map.entry("country_name", "国家"),
            Map.entry("province_name", "省/洲"),
            Map.entry("city_name", "城市"),
            Map.entry("business_address", "经营地址"),
            Map.entry("production_address", "生产地址"),
            Map.entry("post_code", "邮政编码"),
            Map.entry("telephone", "公司总机"),
            Map.entry("certificates_no", "统一社会信用代码"),
            Map.entry("legal_person", "法人代表"),
            Map.entry("establish_date", "成立日期"),
            Map.entry("contact_name", "联系人姓名"),
            Map.entry("sex", "联系人性别"),
            Map.entry("common_mail", "联系人邮箱"),
            Map.entry("contact_code", "联系人编号")
    );

    /**
     * 构建数据库层异常的导入失败信息，尽量解析出具体 Excel 行号与字段。
     * 如 MySQL "Data too long for column 'supplier_website' at row 181" → "第184行[公司网址]数据库写入失败(...)"
     * 说明：报错行号为多值 INSERT 中的第 N 条数据（1-based），数据从表头行之后开始，
     * 因此 Excel 行号 = 报错行号 + 表头占用行数（headRowNumber）。
     *
     * @param e             数据库异常
     * @param headRowNumber 导入模板表头占用行数
     * @param failMsg       i18n 导入失败基础文案
     * @return 带行号与字段的失败信息
     */
    private String buildDbImportErrorMsg(Throwable e, int headRowNumber, String failMsg) {
        String detail = CharSequenceUtil.subBefore(CharSequenceUtil.nullToEmpty(e.getMessage()), '\n', false);
        String rowStr = ReUtil.getGroup1("at row (\\d+)", e.getMessage());
        if (CharSequenceUtil.isBlank(rowStr)) {
            return failMsg + "：" + detail;
        }
        long excelRow = Long.parseLong(rowStr) + headRowNumber;
        String column = ReUtil.getGroup1("for column '([^']+)'", e.getMessage());
        String columnCn = CharSequenceUtil.isBlank(column) ? CharSequenceUtil.EMPTY
                : DB_COLUMN_CN_NAME_MAP.getOrDefault(column, column);
        StringBuilder sb = new StringBuilder(failMsg).append("：第").append(excelRow).append("行");
        if (CharSequenceUtil.isNotBlank(columnCn)) {
            sb.append("[").append(columnCn).append("]");
        }
        sb.append("数据库写入失败（").append(detail).append("）");
        return sb.toString();
    }

    private static void checkContactRequiredFields(List<ImportResult> results,
                                                   ImportValidatorResult importValidatorResult,
                                                   BpSupplierArchivesBaseData baseData,
                                                   Map<String, String> importMessageMap) { // 新增入参：importMessageMap
        boolean isCheckContact = Objects.nonNull(baseData.getContactName())
                || Objects.nonNull(baseData.getSex())
                || Objects.nonNull(baseData.getContactTelephone())
                || Objects.nonNull(baseData.getCommonMail());
        if (isCheckContact) {
            if (Objects.isNull(baseData.getContactName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_NAME_REQUIRED)));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            if (Objects.isNull(baseData.getContactTelephone())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_TELEPHONE_REQUIRED)));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        }
    }

    private static void validChargeUser(Map<String, Long> userMap,
                                        BpSupplierArchivesBaseData i,
                                        List<ImportResult> results,
                                        ImportValidatorResult importValidatorResult,
                                        Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(i.getChargeUserName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_NOT_EMPTY)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        } else {
            String[] chargeUserNames = i.getChargeUserName().split(",");
            List<ImportResult> tempResult = new LinkedList<>();
            for (String e : chargeUserNames) {
                Long userId = userMap.get(e.trim());
                if (ObjectUtil.isNull(userId)) {
                    tempResult.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_NOT_EXIST), e));
                }
            }
            if (tempResult.size() == chargeUserNames.length) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_NOT_EXIST), i.getChargeUserName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            } else {
                results.addAll(tempResult);
            }
        }
    }

    private void saveSupplierOtherInfo(ImportProcess importProcess,
                                       List<ImportValidatorResult> irList,
                                       List<BpChargeUser> chargeUserList,
                                       List<BpCategoryCorrelation> categoryCorrelationList,
                                       List<SysContact> contactList,
                                       List<ContactTypeFiledValue> contactTypeFiledValues) {
        // 持久化分管人信息
        chargeUserService.saveBatch(chargeUserList);
        importProcess.setProcessWithResult(96, irList);
        importProgressService.setProgress(importProcess);
        // 持久化分类关联信息
        categoryCorrelationService.saveBatch(categoryCorrelationList);
        // 持久化联系人
        contactService.saveBatch(contactList);
        importProcess.setProcessWithResult(99, irList);
        importProgressService.setProgress(importProcess);
        // 持久化联系人联系信息
        contactTypeFiledValueService.saveAll(contactTypeFiledValues);
    }

    private void saveSupplierInfo(ImportProcess importProcess,
                                  List<ImportValidatorResult> irList,
                                  List<BpSupplierArchivesBase> supplierArchivesBases,
                                  List<BpSupplierArchivesDetails> supplierArchivesDetails,
                                  SecurityUserInfo user) {


        List<BpSupplierArchivesBase> withCodeSpuList = buildSupplierWithCode(irList, user, supplierArchivesBases);

        // 持久化供货商基本信息
        supplierArchivesService.getBaseMapper().insertBatch(withCodeSpuList);
        importProcess.setProcessWithResult(90, irList);
        importProgressService.setProgress(importProcess);
        // 持久化供货商详细信息
        supplierArchivesDetailsService.saveBatch(supplierArchivesDetails);
        importProcess.setProcessWithResult(93, irList);
        importProgressService.setProgress(importProcess);
    }

    private void buildContactInfo(int number,
                                  BpSupplierArchivesBaseData i,
                                  long supplierId,
                                  SecurityUserInfo user,
                                  List<SysContact> contactList,
                                  List<ContactTypeFiledValue> contactTypeFiledValues,
                                  Map<String, MAuxiliary> mAuxiliaryMap) {
        if (CharSequenceUtil.isNotBlank(i.getContactName())) {
            SysContact contact = new SysContact();
            long contactId = IdWorker.getId();
            contact.setContactId(contactId);
            contact.setModuleId(supplierId);
            contact.setModuleName(ModuleConstants.SUPPLIER);
            contact.setContactCode(String.format(CONTACT_CODE, number));
            contact.setContactName(i.getContactName());
            contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
            contact.setSex(i.getSex());
            contact.setCommonMail(i.getCommonMail());
            contact.setIsDefault(i.getIsDefault());
            contact.setOrgId(user.getOrgId());
            contact.setTenantId(user.getTenantId());
            contact.setCreateBy(i.getCreateBy());
            contact.setCreateName(i.getCreateName());
            // 联系人创建时间跟随所属供货商的创建时间（导入文件中的创建日期），不再取当前时间
            contact.setCreateTime(i.getCreateTime());
            contactList.add(contact);
            dynamicCheckUtil.setContactMode(contactId, i, contactTypeFiledValues, mAuxiliaryMap, user);
        }
    }

    private void buildSupplierArchivesInfo(BpSupplierArchivesBaseData i,
                                           BpSupplierArchivesBase archivesBase,
                                           BpSupplierArchivesDetails archivesDetails,
                                           long supplierId,
                                           SecurityUserInfo user) {
        BeanUtils.copyProperties(i, archivesBase);
        BeanUtils.copyProperties(i, archivesDetails);
        archivesBase.setSupplierId(supplierId);
        archivesBase.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        archivesBase.setOrgId(user.getOrgId());
        archivesBase.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        archivesBase.setDataSource(NumberConstants.INTEGER_ONE);
        archivesBase.setTenantId(user.getTenantId());
        archivesDetails.setDetailsId(IdWorker.getId());
        archivesDetails.setOrgId(user.getOrgId());
        archivesDetails.setTenantId(user.getTenantId());
        archivesDetails.setSupplierId(supplierId);
    }

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    public BaseResult<Object> toChannel(MultipartFile file) throws IOException {
        // 开启进度条任务
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();

        // 声明导入参数对象（sheet1）
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setClazz(BpSupplierArchivesBaseData.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setSheetNo(0);
        importVo.setFileName(file.getOriginalFilename());

        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());

        // 读取excel中的数据进对象
        List<BpSupplierArchivesBaseData> dataList = ExcelImportUtil.read(inputStream, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "supplier", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        //拿到锁就执行
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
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
                    log.error("供货商档案导入异常：{}", e.toString());
                    dataSourceTransactionManager.rollback(transactionStatus);
                    irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    // 设置错误文件
                    writeErrorExcel(user, file, importProcess, bos);
                } catch (Exception e) {
                    log.error("供货商档案导入异常：{}", e.toString(), e);
                    dataSourceTransactionManager.rollback(transactionStatus);
                    // 数据库层异常（如字段超长 Data too long）不能静默吞掉，必须回显到导入进度，并带上具体行号与字段
                    irList.add(ImportValidatorResult.error(
                            buildDbImportErrorMsg(e, importVo.getHeadRowIndex(), importMessageConverter.convertMessage(BpErrorCode.E40037, locale))));
                    importProcess.setProcessWithResult(20, irList);
                    importProgressService.setProgress(importProcess);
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

    public void doExcelImport(List<BpSupplierArchivesBaseData> dataList,
                              ImportProcess importProcess,
                              List<ImportValidatorResult> irList,
                              SecurityUserInfo user, Map<String, String> importMessageMap) {
        // set 实时滚动信息
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        importProcess.setProcessWithResult(5, irList);
        importProgressService.setProgress(importProcess);

        // 查询当前登陆人默认组织下的全部用户
        List<SysUser> allUserInfo = userQueryService.getSysUserByOrgId(user.getOrgId());
        // 用户信息转map key：姓名 val：用户id
        Map<String, Long> userMap = allUserInfo.stream()
                .collect(Collectors.toMap(SysUser::getRealName, SysUser::getUserId, (k1, k2) -> k1));

        // 校验数据集合
        verifyDataList(dataList, irList, userMap, importProcess, user, importMessageMap);

        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResults = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue()
                            && Objects.nonNull(i.getRowNumber())).toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResults.size()));
            importProcess.setProcessWithResult(20, irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(BpErrorCode.E40037);
        }

        // 数据导入
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DATA_VALIDATED_COMPLETE_START_IMPORT), dataList.size()));
        importSupplierBaseInfoInsert(dataList, userMap, user, importProcess, irList, importMessageMap);
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    private void validDate(BpSupplierArchivesBaseData data) {
        // 创建日期格式化：有年月日时分秒就保留时分秒；只有年月日则时分秒为 00:00:00；
        // 为空或格式不正确时替换成系统当前时间
        Date createTime = parseImportDateTime(data.getCreateTimeStr());
        if (Objects.isNull(createTime) || new Date().compareTo(createTime) < 0) {
            createTime = new Date();
        }
        data.setCreateTime(createTime);
        // 成立日期格式化，如果格式不正确，替换成系统当前时间
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setLenient(false);
        try {
            Date establishDate = new Date();
            if (Objects.nonNull(data.getEstablishDateStr())) {
                establishDate = sdf.parse(data.getEstablishDateStr());
            }
            data.setEstablishDate(establishDate);
        } catch (ParseException e) {
            data.setEstablishDate(new Date());
        }
    }

    /**
     * 解析导入的创建日期：优先按 yyyy-MM-dd HH:mm:ss 解析（保留时分秒），
     * 解析失败再按 yyyy-MM-dd 解析（时分秒为 00:00:00）；为空或格式非法返回 null
     *
     * @param dateStr 导入文件中的创建日期字符串
     * @return 解析结果，空/非法返回 null
     */
    private Date parseImportDateTime(String dateStr) {
        if (CharSequenceUtil.isBlank(dateStr)) {
            return null;
        }
        String trim = dateStr.trim();
        SimpleDateFormat datetimeSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        datetimeSdf.setLenient(false);
        try {
            return datetimeSdf.parse(trim);
        } catch (ParseException ignored) {
            // 无时分秒或其他格式，继续按纯日期解析
        }
        SimpleDateFormat dateSdf = new SimpleDateFormat("yyyy-MM-dd");
        dateSdf.setLenient(false);
        try {
            return dateSdf.parse(trim);
        } catch (ParseException e) {
            return null;
        }
    }

    private void validCreateBy(Map<String, Long> userMap, BpSupplierArchivesBaseData i, SecurityUserInfo user) {
        if (CharSequenceUtil.isNotBlank(i.getCreateName())) {
            Long createBy = userMap.get(i.getCreateName());
            if (Objects.isNull(createBy)) {
                i.setCreateName(user.getRealName());
                i.setCreateBy(user.getUserId());
            } else {
                i.setCreateBy(createBy);
            }
        } else {
            i.setCreateName(user.getRealName());
            i.setCreateBy(user.getUserId());
        }
    }

    /**
     * 持久化档案基础信息
     *
     * @param dataList         导入数据
     * @param importMessageMap
     */
    private void importSupplierBaseInfoInsert(List<BpSupplierArchivesBaseData> dataList,
                                              Map<String, Long> userMap,
                                              SecurityUserInfo user,
                                              ImportProcess importProcess,
                                              List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        // 获取导入的所有分类名称集合（去重后的）
        List<String> categoryNames =
                dataList.stream().map(BpSupplierArchivesBaseData::getCategoryName)
                        .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        String ungroupedCategoryId;
        Map<String, Long> categoryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(categoryNames)) {
            // 根据分类名称查询系统中的分类信息
            List<BpCategory> categoryList = categoryService.listCategoryByName(user.getOrgId(), categoryNames);
            // 将分类信息转Map k：分类名称，v：分类id
            categoryMap = categoryList.stream().collect(Collectors
                    .toMap(BpCategory::getCategoryName, BpCategory::getCategoryId, (k1, k2) -> k1));
            // 如果有未录入的分类信息，创建或获取导入未分组分组id
            ungroupedCategoryId = getUngroupedCategoryId(categoryNames, categoryList, user);
            Map<String, Long> finalCategoryMap = categoryMap;
            Set<String> absentCategoryName = categoryNames.stream()
                    .filter(i -> Objects.isNull(finalCategoryMap.get(i))).collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(absentCategoryName)) {
                irList.add(ImportValidatorResult.warn(
                        StrFormatter.format(importMessageMap.get(ImportConstants.SUPPLIER_CATEGORY_NOT_EXIST_IMPORTED_UNGROUPED), String.join(",", absentCategoryName))));
            }
        } else {
            ungroupedCategoryId = getUngroupedCategoryId(categoryNames, List.of(), user);
            irList.add(ImportValidatorResult.warn(importMessageMap.get(ImportConstants.SUPPLIER_CATEGORY_EMPTY_IMPORTED_UNGROUPED)));
        }

        // 获取所有的国家信息
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();
        // 将国家信息映射为以国家id为key的map，value为国家对象
        Map<Long, SysGeographicalCountry> countryMap = countries.stream()
                .collect(Collectors.toMap(SysGeographicalCountry::getId, Function.identity(), (k1, k2) -> k1));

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
        Map<Long, String> continentMap =
                continents.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));

        // 联系人联系信息
        Map<String, MAuxiliary> mAuxiliaryMap = auxiliaryService.getContactAuxMap();
        importProcess.setProcessWithResult(20, irList);
        importProgressService.setProgress(importProcess);
        // 供货商信息map key：供货商名称，value：供货商id
        Map<String, Long> supplierMap = new HashMap<>(dataList.size());
        // 供货商id集合
        List<Long> supplierIds = new LinkedList<>();
        // 供货商基础信息集合
        List<BpSupplierArchivesBase> supplierArchivesBases = new LinkedList<>();
        // 供货商详情信息集合
        List<BpSupplierArchivesDetails> supplierArchivesDetails = new LinkedList<>();
        // 分管人集合
        List<BpChargeUser> chargeUserList = new LinkedList<>();
        // 分类关联关系集合
        List<BpCategoryCorrelation> categoryCorrelationList = new LinkedList<>();
        // 联系人对象集合
        List<SysContact> contactList = new LinkedList<>();
        // 联系方式集合
        List<ContactTypeFiledValue> contactTypeFiledValues = new LinkedList<>();
        int number = NumberConstants.ONE;
        double process = 20;
        double div = NumberUtil.div(60, dataList.size(), NumberConstants.FIVE);
        for (BpSupplierArchivesBaseData i : dataList) {
            if (!supplierMap.containsKey(i.getSupplierName())) {
                number = NumberConstants.ONE;
                long supplierId = IdWorker.getId();
                supplierIds.add(supplierId);
                supplierMap.put(i.getSupplierName(), supplierId);
                // 供货商基本信息对象
                BpSupplierArchivesBase archivesBase = new BpSupplierArchivesBase();
                // 供货商详情信息对象
                BpSupplierArchivesDetails archivesDetails = new BpSupplierArchivesDetails();
                // 构建供货商档案信息
                buildSupplierArchivesInfo(i, archivesBase, archivesDetails, supplierId, user);
                // 国家
                countryAndProvinceHelper(archivesDetails, countries, provinces,
                        cities, countryMap, provinceMap, continentMap);

                supplierArchivesBases.add(archivesBase);
                supplierArchivesDetails.add(archivesDetails);
                // 添加分管人关联信息
                buildChargeUserRelationInfo(i.getChargeUserName(), userMap, supplierId, user, chargeUserList);
                // 添加分类关联信息
                buildCategoryCorrelation(i.getCategoryName(),
                        categoryMap,
                        ungroupedCategoryId,
                        supplierId,
                        categoryCorrelationList);
                i.setIsDefault(0);
                // 联系人
                buildContactInfo(number, i, supplierId, user, contactList, contactTypeFiledValues, mAuxiliaryMap);
            } else {
                number++;
                // 联系人
                i.setIsDefault(1);
                buildContactInfo(number, i, supplierMap.get(i.getSupplierName()),
                        user, contactList, contactTypeFiledValues, mAuxiliaryMap);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 80 ? BigDecimal.valueOf(process).intValue() : 80, irList);
            importProgressService.setProgress(importProcess);
        }
        importProcess.setProcessWithResult(85, irList);
        importProgressService.setProgress(importProcess);
        saveSupplierInfo(importProcess, irList, supplierArchivesBases, supplierArchivesDetails, user);
        saveSupplierOtherInfo(importProcess, irList, chargeUserList,
                categoryCorrelationList, contactList, contactTypeFiledValues);
        // 持久化导入批次
        importBatchService.saveImportBatch(BizSourceBillTypeEnum.SUPPLIER.getValue(), supplierIds);
    }

    private void verifyDataList(List<BpSupplierArchivesBaseData> dataList,
                                List<ImportValidatorResult> irList,
                                Map<String, Long> userMap,
                                ImportProcess importProcess,
                                SecurityUserInfo user, Map<String, String> importMessageMap) {
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));

        // 导入数据编码与系统中数据编码进行重复校验
        List<String> supplierCodes = dataList.stream().map(BpSupplierArchivesBaseData::getSupplierCode).toList();
        List<BpSupplierArchivesBase> archivesBasesByCodes =
                supplierArchivesService.listSupplierArchivesByCodes(user.getOrgId(), supplierCodes);
        importProcess.setProcessWithResult(10, irList);
        importProgressService.setProgress(importProcess);
        List<String> repeatCodes = archivesBasesByCodes.stream()
                .map(BpSupplierArchivesBase::getSupplierCode).filter(CharSequenceUtil::isNotBlank).toList();
        Set<String> duplicateImportCodes = supplierCodes.stream()
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        // 导入供货商名称与系统中供货商名称进行重复校验
        List<String> supplierNames = dataList.stream().map(BpSupplierArchivesBaseData::getSupplierName).toList();
        List<BpSupplierArchivesBase> archivesBasesByNames =
                supplierArchivesService.list(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .in(BpSupplierArchivesBase::getSupplierName, supplierNames)
                        .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId()));
        List<String> repeatNames = archivesBasesByNames.stream()
                .map(BpSupplierArchivesBase::getSupplierName).filter(CharSequenceUtil::isNotBlank).toList();

        // key：编码:供货商名称:联系人名称 val：对象本身
        // 用于校验导入数据的唯一性
        Map<String, BpSupplierArchivesBaseData> uniquenessMap = new HashMap<>();
        importProcess.setProcessWithResult(15, irList);
        importProgressService.setProgress(importProcess);
        dataList.forEach(i -> {
            // 导入返回信息
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(i.getRowIndex());
            // 返回的错误信息集合
            List<ImportResult> results = new LinkedList<>();

            // 字段长度校验
//            importValidUtil.checkLength(i, results, importValidatorResult);
            List<ImportResult> validate = ValidatorUtil.validate(i);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            // 校验联系人必填项
            validContact(i, results, importValidatorResult, importMessageMap);

            // 校验供货商姓名和编码
            validSupplierNameAndCode(i, results, importValidatorResult, uniquenessMap, repeatCodes,
                    duplicateImportCodes, repeatNames, importMessageMap);

            // 校验分管人
            validChargeUser(userMap, i, results, importValidatorResult, importMessageMap);

            // 性别处理
            validSex(i);

            // 创建日期处理
            validDate(i);

            // 供货商级别处理
            i.setSupplierLevel(validSupplierLvl(i));

            // 创建人处理
            validCreateBy(userMap, i, user);

            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            importValidatorResult.setResults(results);
            irList.add(importValidatorResult);

            importProcess.setProcessWithResult(20, irList);
            importProgressService.setProgress(importProcess);
        });
    }

    private void validContact(BpSupplierArchivesBaseData i,
                              List<ImportResult> results,
                              ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) {
        // 联系人姓名空值校验
        if (CharSequenceUtil.isBlank(i.getContactName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_NAME_NOT_EMPTY)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
        if (CharSequenceUtil.isBlank(i.getContactTelephone())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CONTACT_TELEPHONE_NOT_EMPTY)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        }
    }

    private void validSupplierNameAndCode(BpSupplierArchivesBaseData i,
                                          List<ImportResult> results,
                                          ImportValidatorResult importValidatorResult,
                                          Map<String, BpSupplierArchivesBaseData> uniquenessMap,
                                          List<String> repeatCodes,
                                          Set<String> duplicateImportCodes,
                                          List<String> repeatNames, Map<String, String> importMessageMap) {
        // 供货商名称空值校验
        if (CharSequenceUtil.isBlank(i.getSupplierName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_NAME_NOT_EMPTY)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        } else {
            if (repeatNames.contains(i.getSupplierName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_NAME_EXISTED), i.getSupplierName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            checkUniqueness(i, results, importValidatorResult, uniquenessMap, importMessageMap);
        }
        if (CharSequenceUtil.isNotBlank(i.getSupplierCode())) {
            importValidatorResult.setCode(i.getSupplierCode());
            if (repeatCodes.contains(i.getSupplierCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CODE_EXISTED), i.getSupplierCode()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            if (duplicateImportCodes.contains(i.getSupplierCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CODE_DUPLICATE), i.getSupplierCode()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
        }
    }

    private void validSex(BpSupplierArchivesBaseData data) {
        if (ObjectUtil.isNotNull(data.getSex())) {
            String sex = data.getSex().trim();
            if (GenderTypeEnum.MAN.getDesc().equals(sex)) {
                data.setSex(GenderTypeEnum.MAN.getVal().toString());
            } else if (GenderTypeEnum.WOMAN.getDesc().equals(sex)) {
                data.setSex(GenderTypeEnum.WOMAN.getVal().toString());
            } else {
                data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
            }
        } else {
            // 性别为空默认【未知】，不再默认【男】
            data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
        }
    }

    private Integer validSupplierLvl(BpSupplierArchivesBaseData data) {
        if (CharSequenceUtil.isNotBlank(data.getLevelName())) {
            String lvlStr = data.getLevelName().trim();
            Integer supplierLevel;
            switch (lvlStr) {
                case "五星" -> supplierLevel = BpLevelTypeEnum.FIVE_STAR.getVal();
                case "四星" -> supplierLevel = BpLevelTypeEnum.FOUR_STAR.getVal();
                case "二星" -> supplierLevel = BpLevelTypeEnum.TWO_STAR.getVal();
                case "一星" -> supplierLevel = BpLevelTypeEnum.ONE_STAR.getVal();
                default -> supplierLevel = BpLevelTypeEnum.THREE_STAR.getVal();
            }
            return supplierLevel;
        } else {
            return BpLevelTypeEnum.THREE_STAR.getVal();
        }
    }

    /**
     * 睿贝数据导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    public BaseResult<Object> rebeeToChannel(MultipartFile file, HttpServletResponse response) {
        // 开启进度条任务
        ImportProcess importProcess = ImportProcessTask.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        // 声明导入参数对象（sheet1）
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setClazz(BpRebeeSupplierArchivesBaseData.class);
        importVo.setDataRowIndex(1);
        importVo.setSheetNo(0);
        List<BpRebeeSupplierArchivesBaseData> dataList =
                ExcelImportUtil.read(file, importVo, rebeeImportValidUtil, response);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        // 加锁
        SecurityUserInfo user = SecurityUtil.getUser();
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "supplier", user.getOrgId());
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
                    doRebeeExcelImport(dataList, importProcess, irList, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProgressService.setProgress(importProcess);
                    dataSourceTransactionManager.commit(transactionStatus);
                } catch (Exception e) {
                    log.error("rebee供货商档案导入异常", e);
                    dataSourceTransactionManager.rollback(transactionStatus);
                    // 数据库层异常不能静默吞掉，必须回显到导入进度，并带上具体行号与字段（rebee 模板表头占 1 行）
                    irList.add(ImportValidatorResult.error(
                            buildDbImportErrorMsg(e, 1, importMessageConverter.convertMessage(BpErrorCode.E40036, locale))));
                    importProcess.setProcessWithResult(20, irList);
                    importProgressService.setProgress(importProcess);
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

    public void doRebeeExcelImport(List<BpRebeeSupplierArchivesBaseData> dataList,
                                   ImportProcess importProcess,
                                   List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        importProcess.setProcessWithResult(5, irList);
        importProgressService.setProgress(importProcess);
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUser> allUserInfo = userQueryService.getSysUserByOrgId(user.getOrgId());
        // 用户信息转map key：姓名 val：用户id
        Map<String, Long> userMap = allUserInfo.stream()
                .collect(Collectors.toMap(SysUser::getRealName, SysUser::getUserId, (k, v) -> null));
        // 校验数据集合
        verifyRebeeDataList(dataList, irList, userMap, importProcess, user, importMessageMap);
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResults = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue()
                            && Objects.nonNull(i.getRowNumber())).toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResults.size()));
            importProcess.setProcessWithResult(20, irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(BpErrorCode.E40036);
        }
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DATA_VALIDATED_COMPLETE_START_IMPORT), dataList.size()));
        // 数据导入
        rebeeSupplierBaseInfoInsert(dataList, userMap, user, importProcess, irList);
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    private void verifyRebeeDataList(List<BpRebeeSupplierArchivesBaseData> dataList,
                                     List<ImportValidatorResult> irList,
                                     Map<String, Long> userMap,
                                     ImportProcess importProcess,
                                     SecurityUserInfo user, Map<String, String> importMessageMap) {
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        // 获取重复编码
        List<String> supplierCodes = dataList.stream().map(BpRebeeSupplierArchivesBaseData::getSupplierCode).toList();
        List<BpSupplierArchivesBase> archivesBasesByCodes = supplierArchivesService
                .list(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .in(BpSupplierArchivesBase::getSupplierCode, supplierCodes)
                        .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId()));
        List<String> repeatCodes = archivesBasesByCodes.stream().map(BpSupplierArchivesBase::getSupplierCode).toList();

        importProcess.setProcessWithResult(15, irList);
        importProgressService.setProgress(importProcess);
        dataList.forEach(i -> {
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(i.getRowIndex());
            List<ImportResult> results = new LinkedList<>();
            List<ImportResult> validate = ValidatorUtil.validate(i);
            if (CollUtil.isNotEmpty(validate)) {
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
                results.addAll(validate);
            }
            if (CharSequenceUtil.isBlank(i.getSupplierName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_NAME_NOT_EMPTY)));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            }
            if (CharSequenceUtil.isBlank(i.getSupplierCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CODE_NOT_EMPTY)));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            } else {
                importValidatorResult.setCode(i.getSupplierCode());
                if (repeatCodes.contains(i.getSupplierCode())) {
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CODE_DUPLICATE)));
                    importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
                }
            }
            importProcess.setProcessWithResult(20, irList);
            importProgressService.setProgress(importProcess);
            // 校验分管人
            validRebeeChargeUser(userMap, i, results, importValidatorResult, importMessageMap);
            // 性别处理
            validRebeeSex(i);
            // 默认联系人处理
            validDefault(i);
            // 供货商级别处理
            validRebeeSupplierLvl(i);
            importValidatorResult.setResults(results);
            if (!ImportResultTypeEnum.NORMAL.getValue().equals(importValidatorResult.getState())) {
                irList.add(importValidatorResult);
            }
        });
    }

    private void validRebeeChargeUser(Map<String, Long> userMap,
                                      BpRebeeSupplierArchivesBaseData i,
                                      List<ImportResult> results,
                                      ImportValidatorResult importValidatorResult, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(i.getChargeUserName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_NOT_EMPTY)));
            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
        } else {
            String[] chargeUserNames = i.getChargeUserName().split(",");
            List<ImportResult> tempResult = new LinkedList<>();
            for (String e : chargeUserNames) {
                Long userId = userMap.get(e);
                if (ObjectUtil.isNull(userId)) {
                    tempResult.add(ImportResult.warn(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_NOT_EXIST), e));
                }
            }
            if (tempResult.size() == chargeUserNames.length) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SUPPLIER_CHARGE_USER_ALL_NOT_EXIST), i.getChargeUserName()));
                importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
            } else {
                results.addAll(tempResult);
            }
        }
    }

    private void validRebeeSupplierLvl(BpRebeeSupplierArchivesBaseData data) {
        if (CharSequenceUtil.isNotBlank(data.getLevelName())) {
            String lvlStr = data.getLevelName().trim();
            switch (lvlStr) {
                case "A级别" -> data.setLevelName(BpLevelTypeEnum.FIVE_STAR.getVal().toString());
                case "B级别" -> data.setLevelName(BpLevelTypeEnum.FOUR_STAR.getVal().toString());
                case "D级别" -> data.setLevelName(BpLevelTypeEnum.TWO_STAR.getVal().toString());
                default -> data.setLevelName(BpLevelTypeEnum.THREE_STAR.getVal().toString());
            }
        } else {
            data.setLevelName(BpLevelTypeEnum.THREE_STAR.getVal().toString());
        }
    }

    private void validDefault(BpRebeeSupplierArchivesBaseData data) {
        if (ObjectUtil.isNotNull(data.getMinContact())) {
            String minContact = data.getMinContact().trim();
            if ("是".equals(minContact)) {
                data.setIsDefault(0);
            } else {
                data.setIsDefault(1);
            }
        }
    }

    private void validRebeeSex(BpRebeeSupplierArchivesBaseData data) {
        if (ObjectUtil.isNotNull(data.getSex())) {
            String sex = data.getSex().trim();
            if (GenderTypeEnum.MAN.getDesc().equals(sex)) {
                data.setSex(GenderTypeEnum.MAN.getVal().toString());
            } else if (GenderTypeEnum.WOMAN.getDesc().equals(sex)) {
                data.setSex(GenderTypeEnum.WOMAN.getVal().toString());
            } else {
                data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
            }
        } else {
            data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
        }
    }

    /**
     * 持久化档案基础信息
     *
     * @param dataList 导入数据
     */
    private void rebeeSupplierBaseInfoInsert(List<BpRebeeSupplierArchivesBaseData> dataList,
                                             Map<String, Long> userMap,
                                             SecurityUserInfo user,
                                             ImportProcess importProcess,
                                             List<ImportValidatorResult> irList) {
        // 获取导入的所有分类名称集合（去重后的）
        List<String> categoryNames =
                dataList.stream().map(BpRebeeSupplierArchivesBaseData::getCategoryName).distinct().toList();
        List<BpCategory> categoryList = categoryService.list(new LambdaQueryWrapper<BpCategory>()
                .in(BpCategory::getCategoryName, categoryNames).eq(BpCategory::getOrgId, user.getOrgId()));
        Map<String, Long> categoryMap = categoryList.stream().collect(Collectors
                .toMap(BpCategory::getCategoryName, BpCategory::getCategoryId, (c1, c2) -> null));
        String ungroupedCategoryId = getUngroupedCategoryId(categoryNames, categoryList, user);
        // 获取所有的国家信息
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();
        // 将国家信息映射为以国家id为key的map，value为国家对象
        Map<Long, SysGeographicalCountry> countryMap = countries.stream()
                .collect(Collectors.toMap(SysGeographicalCountry::getId, Function.identity(), (k, v) -> k));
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
        Map<Long, String> continentMap =
                continents.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));
        // 联系人联系信息
        Map<String, MAuxiliary> mAuxiliaryMap = auxiliaryService.getContactAuxMap();
        importProcess.setProcessWithResult(20, irList);
        importProgressService.setProgress(importProcess);
        Map<String, Long> supplierMap = new HashMap<>(dataList.size());
        List<Long> supplierIds = new LinkedList<>();
        List<BpSupplierArchivesBase> supplierArchivesBases = new LinkedList<>();
        List<BpSupplierArchivesDetails> supplierArchivesDetails = new LinkedList<>();
        List<BpChargeUser> chargeUserList = new LinkedList<>();
        List<BpCategoryCorrelation> categoryCorrelationList = new LinkedList<>();
        List<SysContact> contactList = new LinkedList<>();
        List<ContactTypeFiledValue> contactTypeFiledValues = new LinkedList<>();
        List<SysBankAccount> bankAccountList = new LinkedList<>();
        int number = NumberConstants.ONE;
        double process = 20;
        double div = NumberUtil.div(50, dataList.size(), NumberConstants.FIVE);
        for (BpRebeeSupplierArchivesBaseData i : dataList) {
            if (!supplierMap.containsKey(i.getSupplierCode())) {
                number = NumberConstants.ONE;
                long supplierId = IdWorker.getId();
                supplierIds.add(supplierId);
                supplierMap.put(i.getSupplierCode(), supplierId);
                BpSupplierArchivesBase archivesBase = new BpSupplierArchivesBase();
                BpSupplierArchivesDetails archivesDetails = new BpSupplierArchivesDetails();
                buildRebeeSupplierArchivesInfo(i, archivesBase, archivesDetails, supplierId);
                // 国家
                countryAndProvinceHelper(archivesDetails, countries, provinces,
                        cities, countryMap, provinceMap, continentMap);
                // 主营产品
                if (CharSequenceUtil.isNotBlank(i.getMainProduct())) {
                    List<String> mainProduct = Arrays.stream(i.getMainProduct().split(";")).distinct().toList();
                    archivesBase.setMainProduct(String.join(",", mainProduct));
                }
                archivesBase.setDataSource(NumberConstants.INTEGER_ONE);
                supplierArchivesBases.add(archivesBase);
                supplierArchivesDetails.add(archivesDetails);
                // 添加分管人关联信息
                buildChargeUserRelationInfo(i.getChargeUserName(), userMap, supplierId, user, chargeUserList);
                // 添加分类关联信息
                buildCategoryCorrelation(i.getCategoryName(),
                        categoryMap, ungroupedCategoryId, supplierId, categoryCorrelationList);
                // 联系人
                buildRebeeContactInfo(number, i, supplierId, user, contactList, contactTypeFiledValues, mAuxiliaryMap);
                // 银行账户
                buildBandAccountInfo(i, supplierId, bankAccountList, user, 0);
            } else {
                number++;
                // 联系人
                buildRebeeContactInfo(number, i, supplierMap.get(i.getSupplierCode()),
                        user, contactList, contactTypeFiledValues, mAuxiliaryMap);
                // 银行账户
                buildBandAccountInfo(i, supplierMap.get(i.getSupplierCode()), bankAccountList, user, 1);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 70 ? BigDecimal.valueOf(process).intValue() : 70, irList);
            importProgressService.setProgress(importProcess);
        }
        importProcess.setProcessWithResult(70, irList);
        importProgressService.setProgress(importProcess);
        // 持久化供货商基本信息
        List<BpSupplierArchivesBase> withCodeSpuList = buildSupplierWithCode(irList, user, supplierArchivesBases);
        supplierArchivesService.getBaseMapper().insertBatch(withCodeSpuList);
        importProcess.setProcessWithResult(75, irList);
        importProgressService.setProgress(importProcess);
        // 持久化供货商详细信息
        supplierArchivesDetailsService.saveBatch(supplierArchivesDetails);
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);
        // 持久化分管人信息
        chargeUserService.saveBatch(chargeUserList);
        importProcess.setProcessWithResult(85, irList);
        importProgressService.setProgress(importProcess);
        // 持久化分类关联信息
        categoryCorrelationService.saveBatch(categoryCorrelationList);
        // 持久化联系人
        contactService.saveBatch(contactList);
        importProcess.setProcessWithResult(90, irList);
        importProgressService.setProgress(importProcess);
        // 持久化联系人联系信息
        contactTypeFiledValueService.saveAll(contactTypeFiledValues);
        // 持久化银行账号信息
        bankAccountService.saveBatch(bankAccountList);
        importProcess.setProcessWithResult(95, irList);
        importProgressService.setProgress(importProcess);
        // 持久化导入批次
        importBatchService.saveImportBatch(BizSourceBillTypeEnum.SUPPLIER.getValue(), supplierIds);
    }

    @NotNull
    public List<BpSupplierArchivesBase> buildSupplierWithCode(List<ImportValidatorResult> irList, SecurityUserInfo user, List<BpSupplierArchivesBase> supplierArchivesBases) {
        List<BpSupplierArchivesBase> withCodeSpuList = supplierArchivesBases.stream().filter(v -> CharSequenceUtil.isNotBlank(v.getSupplierCode())).collect(Collectors.toList());
        List<BpSupplierArchivesBase> withOutCodeSpuList = supplierArchivesBases.stream().filter(v -> CharSequenceUtil.isBlank(v.getSupplierCode())).collect(Collectors.toList());

        if (CollUtil.isNotEmpty(withOutCodeSpuList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (BpSupplierArchivesBase archivesBase : withOutCodeSpuList) {
                Long supplierId = archivesBase.getSupplierId();
                if (billIds.contains(supplierId)) {
                    continue;
                }
                billIds.add(supplierId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(supplierId);
                billIdAndBillCodes.add(bill);
            }
            // 填充供货商编码
            try {
                BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.SUPPLIERS, BizSourceBillTypeEnum.SUPPLIER,
                        user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                for (BpSupplierArchivesBase archivesBase : withOutCodeSpuList) {
                    archivesBase.setSupplierCode(billCodeMap.get(archivesBase.getSupplierId()));
                }
            } catch (ServiceException e) {
                ImportValidatorResult validatorResult = ImportValidatorResult.error(e.getMessage());
                validatorResult.setRowNumber(4);
                irList.add(validatorResult);
                throw new ServiceException(BpErrorCode.E40037);
            }
        }
        withCodeSpuList.addAll(withOutCodeSpuList);
        return withCodeSpuList;
    }

    private static void buildBandAccountInfo(BpRebeeSupplierArchivesBaseData i,
                                             long supplierId,
                                             List<SysBankAccount> bankAccountList,
                                             SecurityUserInfo user,
                                             int isDefault) {
        if (CharSequenceUtil.isNotBlank(i.getBankAccount())) {
            SysBankAccount bankAccount = new SysBankAccount();
            bankAccount.setBankOfDeposit(i.getBankOfDeposit());
            bankAccount.setBankAddress(i.getBankAddress());
            bankAccount.setBankAccount(i.getBankAccount());
            bankAccount.setAccountName(i.getAccountName());
            bankAccount.setSwiftAccount(i.getSwiftAccount());
            bankAccount.setUnionPayNo(i.getUnionPayNo());
            bankAccount.setIsDefault(isDefault);
            bankAccount.setModuleName(ModuleConstants.SUPPLIER);
            bankAccount.setModuleId(supplierId);
            bankAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
            bankAccount.setOrgId(user.getOrgId());
            bankAccountList.add(bankAccount);
        }
    }

    private void buildRebeeContactInfo(int number,
                                       BpRebeeSupplierArchivesBaseData i,
                                       long supplierId,
                                       SecurityUserInfo user,
                                       List<SysContact> contactList,
                                       List<ContactTypeFiledValue> contactTypeFiledValues,
                                       Map<String, MAuxiliary> mAuxiliaryMap) {
        if (CharSequenceUtil.isNotBlank(i.getContactName())) {
            SysContact contact = new SysContact();
            long contactId = IdWorker.getId();
            contact.setContactId(contactId);
            contact.setModuleId(supplierId);
            contact.setModuleName(ModuleConstants.SUPPLIER);
            contact.setContactCode(String.format(CONTACT_CODE, number));
            contact.setContactName(i.getContactName());
            contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
            contact.setSex(i.getSex());
            contact.setCommonMail(i.getCommonMail());
            contact.setIsDefault(i.getIsDefault());
            contact.setOrgId(user.getOrgId());
            contactList.add(contact);
            dynamicCheckUtil.setContactMode(contactId, i, contactTypeFiledValues, mAuxiliaryMap, user);
        }
    }

    private static void buildCategoryCorrelation(String categoryName,
                                                 Map<String, Long> categoryMap,
                                                 String ungroupedCategoryId,
                                                 long supplierId,
                                                 List<BpCategoryCorrelation> categoryCorrelationList) {
        BpCategoryCorrelation categoryCorrelation = new BpCategoryCorrelation();
        Long categoryId = categoryMap.get(categoryName);
        if (CharSequenceUtil.isBlank(categoryName)) {
            categoryId = Long.valueOf(ungroupedCategoryId);
        }
        if (ObjectUtil.isNull(categoryId) && ObjectUtil.isNotNull(ungroupedCategoryId)) {
            categoryId = Long.valueOf(ungroupedCategoryId);
        }
        categoryCorrelation.setObjId(supplierId);
        categoryCorrelation.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
        categoryCorrelation.setCategoryId(categoryId);
        categoryCorrelationList.add(categoryCorrelation);
    }

    @Nullable
    private String getUngroupedCategoryId(List<String> categoryNames,
                                          List<BpCategory> categoryList,
                                          SecurityUserInfo user) {
        String categoryName = "导入未分组";
        String ungroupedCategoryId = null;
        if (CollUtil.isEmpty(categoryNames) || categoryNames.size() != categoryList.size()) {
            List<BpCategory> categories =
                    categoryService.listCategoryByName(user.getOrgId(), List.of(categoryName));
            if (CollUtil.isEmpty(categories)) {
                BpCategoryVo categoryVo = new BpCategoryVo();
                categoryVo.setOrgId(user.getOrgId());
                categoryVo.setParentId(0L);
                categoryVo.setCategoryName("导入未分组");
                categoryVo.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
                ungroupedCategoryId = categoryService.save(categoryVo).getData();
            } else {
                ungroupedCategoryId = categories.get(0).getCategoryId().toString();
            }
        }
        return ungroupedCategoryId;
    }

    private static void buildChargeUserRelationInfo(String chargeUserName,
                                                    Map<String, Long> userMap,
                                                    long supplierId,
                                                    SecurityUserInfo user,
                                                    List<BpChargeUser> chargeUserList) {
        if (CharSequenceUtil.isNotBlank(chargeUserName)) {
            List<String> chargeUserNameList = Arrays.asList(chargeUserName.split(","));
            chargeUserNameList.forEach(u -> {
                if (ObjectUtil.isNotNull(userMap.get(u))) {
                    BpChargeUser chargeUser = new BpChargeUser();
                    chargeUser.setObjId(supplierId);
                    chargeUser.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
                    chargeUser.setOrgId(user.getOrgId());
                    chargeUser.setUserId(userMap.get(u));
                    chargeUserList.add(chargeUser);
                }
            });
        }
    }

    private void buildRebeeSupplierArchivesInfo(BpRebeeSupplierArchivesBaseData i,
                                                BpSupplierArchivesBase archivesBase,
                                                BpSupplierArchivesDetails archivesDetails,
                                                long supplierId) {
        BeanUtils.copyProperties(i, archivesBase);
        BeanUtils.copyProperties(i, archivesDetails);
        archivesBase.setSupplierId(supplierId);
        archivesBase.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        if (CharSequenceUtil.isNotBlank(archivesBase.getSupplierName())
                && archivesBase.getSupplierName().length() > 64) {
            archivesBase.setSupplierName(archivesBase.getSupplierName().substring(0, 64));
        }
        if (CharSequenceUtil.isNotBlank(archivesDetails.getCompanyProfile())
                && archivesDetails.getCompanyProfile().length() > 2000) {
            archivesDetails.setCompanyProfile(archivesDetails.getCompanyProfile().substring(0, 2000));
        }
        Integer lvl = NumberConstants.INTEGER_THREE;
        try {
            lvl = Integer.valueOf(i.getLevelName());
        } catch (NumberFormatException e) {
            log.info("rebee Data import, vendor level conversion exception: {}", i.getLevelName());
        }
        archivesBase.setSupplierLevel(lvl);
        archivesBase.setOrgId(SecurityUtil.getUser().getOrgId());
        archivesBase.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        archivesDetails.setOrgId(SecurityUtil.getUser().getOrgId());
        archivesDetails.setSupplierId(supplierId);
    }

    private void countryAndProvinceHelper(BpSupplierArchivesDetails data,
                                          List<SysGeographicalCountry> countries,
                                          List<SysGeographicalProvince> provinces,
                                          List<SysGeographicalArea> cities,
                                          Map<Long, SysGeographicalCountry> countryMap,
                                          Map<Long, SysGeographicalProvince> provinceMap,
                                          Map<Long, String> continentMap) {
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
                    Long continentId = Long.valueOf(country.getContinentId());
                    data.setRegion(continentMap.get(continentId));
                } catch (Exception e) {
                    log.info("The country does not match the continent id：{}", country.getContinentId());
                }
            }
        }
        if (CharSequenceUtil.isNotBlank(data.getProvinceName())) {
            // 从省份信息中找到地区名为data.getRebeeRegionName()的省份对象
            Optional<SysGeographicalProvince> firstProvince = provinces.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getCname())
                            && i.getCname().startsWith(data.getProvinceName())).findFirst();
            // 如果找到了匹配的省份对象
            if (firstProvince.isPresent()) {
                SysGeographicalProvince province = firstProvince.get();
                // 设置data的provinceId为匹配的省份id
                data.setProvinceId(Math.toIntExact(province.getId()));
                // 设置data的provinceName为匹配的省份名
                data.setProvinceName(province.getCname());
                // 设置data的countryId为匹配的省份所属的国家id
                data.setCountryId(Math.toIntExact(province.getCountryId()));
                // 设置data的countryName为匹配的省份所属的国家名
                data.setCountryName(countryMap.get(province.getCountryId()).getCname());
                // 设置data的region为匹配的国家所属的大洲id
                if (ObjectUtil.isNotNull(countryMap.get(province.getCountryId()).getContinentId())) {
                    try {
                        Long continentId = Long.valueOf(countryMap.get(province.getCountryId()).getContinentId());
                        data.setRegion(continentMap.get(continentId));
                    } catch (Exception e) {
                        log.info("The ProvinceName does not match the continent id：{}",
                                countryMap.get(province.getCountryId()).getContinentId());
                    }
                }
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
                    // 设置data的countryId为匹配的省份所属的国家id
                    data.setCountryId(Math.toIntExact(province1.getCountryId()));
                }
                // 获取匹配的省份所属的国家对象
                SysGeographicalCountry country1 = countryMap.get(province1.getCountryId());
                if (ObjectUtil.isNotNull(country1)) {
                    // 设置data的countryName为匹配的国家名
                    data.setCountryName(country1.getCname());
                    // 设置data的region为匹配的国家所属的大洲id
                    data.setRegion(continentMap.get(Long.valueOf(country1.getContinentId())));
                }
            }
        }
    }
}
