package com.huake.erp.system.service.rule;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.ModuleEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleHistory;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.entity.buildin.MCodeRuleBill;
import com.huake.erp.model.system.entity.buildin.MCodeRuleSegment;
import com.huake.erp.model.system.enums.CodeRuleDateLevelEnum;
import com.huake.erp.model.system.enums.CodeRuleResetCycleEnum;
import com.huake.erp.model.system.enums.CodeRuleTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.util.DecimalToBase36;
import com.huake.erp.model.system.util.SecureBusinessEntropy;
import com.huake.erp.model.system.util.TimeFingerprintGenerator;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysCodeRuleAddVo;
import com.huake.erp.model.system.vo.req.SysCodeRuleQueryVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysCodeRuleBillMapper;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysBuildInDataRelateService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;

/**
 * 针对表【sys_code_rule_module_bill(模板单据信息表)】的数据库操作Service实现
 *
 * @author Liuzy
 * @since 2023-02-21
 */
@Slf4j
@Service(value = "codeRuleBillService")
public class SysCodeRuleBillService extends ServiceImpl<SysCodeRuleBillMapper, SysCodeRuleBill> {

    @Resource
    private SysCodeRuleBillService selfService;

    @Resource
    private SysRuleBillService sysRuleBillService;

    @Resource
    private SysCodeRuleSegmentService codeRuleSegmentService;

    @Resource
    private SysCodeRuleHistoryService codeRuleHistoryService;

    @Resource
    private SysBuildInDataRelateService buildInDataRelateService;

    @Resource
    private MCodeRuleService mCodeRuleService;

    @Resource
    private MCodeRuleSegmentService mCodeRuleSegmentService;

    @Resource
    private SysCodeRuleBillBeforeService sysCodeRuleBillBeforeService;
    @Resource
    private MessageSource messageSource;

    /**
     * 根据moduleId查询列表
     *
     * @param reqVo 查询参数
     * @return 结果
     */
    public BaseResult<Page<SysCodeRuleBill>> codeRuleList(SysCodeRuleQueryVo reqVo) {
        Page<SysCodeRuleBill> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
        reqVo.setPvId(user.getPvId());

        // 第一步：查询主表数据（用于分页）
        Page<SysCodeRuleBill> mainPage = baseMapper.codeRuleListMain(reqVo, page);

        if (CollUtil.isEmpty(mainPage.getRecords())) {
            return BaseResult.ofSuccess(mainPage);
        }

        // 第二步：根据主表数据的billId查询分段数据
        List<Long> billIds = mainPage.getRecords().stream()
                .map(SysCodeRuleBill::getBillId)
                .collect(Collectors.toList());

        List<SysCodeRuleSegment> segments = baseMapper.selectSegmentsByBillIds(billIds, user.getOrgId(), user.getTenantId());

        // 第三步：将分段数据组装到主表数据中
        Map<Long, List<SysCodeRuleSegment>> segmentMap = segments.stream()
                .collect(Collectors.groupingBy(SysCodeRuleSegment::getBillId));

        mainPage.getRecords().forEach(bill -> {
            List<SysCodeRuleSegment> billSegments = segmentMap.get(bill.getBillId());
            if (CollUtil.isNotEmpty(billSegments)) {
                bill.setSegmentList(billSegments);
            }
        });

        // 国际化处理
        applyBillNameI18n(mainPage.getRecords());
        return BaseResult.ofSuccess(mainPage);
    }

    /**
     * 应用单据名称国际化处理
     *
     * @param records 编码规则单据列表
     */
    private void applyBillNameI18n(List<SysCodeRuleBill> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysCodeRuleBill bill : records) {
            if (bill != null && StringUtils.isNotBlank(bill.getBillCode()) && StringUtils.isNotBlank(bill.getBillName())) {
                String billKey = "bill." + bill.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, bill.getBillName(), locale);
                bill.setBillName(i18nBillName);
            }
        }
    }


    /**
     * 获取详情
     *
     * @param billId 单据ID
     * @return 结果
     */
    public BaseResult<SysCodeRuleBill> getDetail(Long billId) {
        // 组织参与查询条件，其它组织的编码规则查不到即按无数据处理
        return BaseResult.ofSuccess(baseMapper.getDetail(billId, SecurityUtil.getUser().getOrgId()));
    }


    /**
     * 新增编码规则
     *
     * @param codeRuleAddVo 对象
     * @return 返回新增插入数量
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(SysCodeRuleAddVo codeRuleAddVo) {

        if (CharSequenceUtil.isBlank(codeRuleAddVo.getBillKey())) {
            codeRuleAddVo.setBillKey(PinyinUtil.getFirstLetter(codeRuleAddVo.getBillName(), "").toUpperCase());
        }
        // 校验编码规则是否合法
        validCodeRule(codeRuleAddVo);
        // 校验预置编码是否存在 如不存在 提示
        MCodeRuleBill mCodeRuleBill = mCodeRuleService.getByModuleIdAndSysBillId(codeRuleAddVo.getModuleId(), codeRuleAddVo.getSysBillId());
        if (Objects.isNull(mCodeRuleBill)) {
            throw new ServiceException(AdminErrorCode.E16677);
        }
        String codeUniqueKey = generateCodeUniqueKey(codeRuleAddVo);
        checkUniqueKey(codeRuleAddVo, codeUniqueKey, null);

        SysCodeRuleBill sysCodeRuleBill = new SysCodeRuleBill();
        BeanUtil.copyProperties(codeRuleAddVo, sysCodeRuleBill);

        SecurityUserInfo user = SecurityUtil.getUser();
        sysCodeRuleBill.setOrgId(user.getOrgId());
        sysCodeRuleBill.setCreateBy(user.getUserId());
        sysCodeRuleBill.setCreateTime(new Date());
        sysCodeRuleBill.setIsBuildIn(false);
        sysCodeRuleBill.setCodeUniqueKey(codeUniqueKey);
        // 新建的默认是禁用的
        sysCodeRuleBill.setIsEnabled(EnableDisableEnum.DISABLE.getValue());
        int inserted = baseMapper.insert(sysCodeRuleBill);
        if (inserted > 0) {
            for (SysCodeRuleSegment codeRuleSegment : codeRuleAddVo.getSegmentList()) {
                codeRuleSegment.setBillId(sysCodeRuleBill.getBillId());
                codeRuleSegment.setTenantId(user.getTenantId());
                codeRuleSegment.setOrgId(user.getOrgId());
                codeRuleSegment.setUniqueSegmentKey(codeRuleSegmentService.buildUniqueSegmentKey(sysCodeRuleBill, codeRuleSegment));
            }
            codeRuleSegmentService.saveBatch(codeRuleAddVo.getSegmentList());
        }
        return BaseResult.ofSuccess();
    }

    private void checkUniqueKey(SysCodeRuleAddVo codeRuleAddVo, String codeUniqueKey, Long billId) {
        SysCodeRuleQueryVo queryVo = new SysCodeRuleQueryVo();
        queryVo.setSysBillIds(Lists.newArrayList(codeRuleAddVo.getSysBillId()));
        queryVo.setModuleId(codeRuleAddVo.getModuleId());

        SecurityUserInfo user = SecurityUtil.getUser();
        queryVo.setOrgId(user.getOrgId());
        queryVo.setTenantId(user.getTenantId());
        if (Objects.nonNull(billId)) {
            queryVo.setNonBillIds(Lists.newArrayList(billId));
        }
        queryVo.setCodeUniqueKey(codeUniqueKey);
        int uniqueKey = baseMapper.checkUniqueKey(queryVo);
        if (uniqueKey > 0) {
            throw new ServiceException(AdminErrorCode.E16678);
        }
    }


    /**
     * 生成编码唯一标识
     *
     * @param codeRuleAddVo 添加参数
     * @return 结果
     */
    public String generateCodeUniqueKey(SysCodeRuleAddVo codeRuleAddVo) {
        StringBuilder codeUniqueKey = new StringBuilder();
        codeUniqueKey.append(codeRuleAddVo.getModuleId()).append(codeRuleAddVo.getSysBillId());

        for (SysCodeRuleSegment codeRuleSegment : codeRuleAddVo.getSegmentList()) {
            codeUniqueKey
                    .append(codeRuleSegment.getSegmentType())
                    .append(codeRuleSegment.getSegmentValue().toUpperCase())
                    .append(codeRuleSegment.getSegmentOrder())
                    .append(codeRuleSegment.getSegmentSeparator())
                    .append(codeRuleSegment.getSegmentLevel())
                    .append(codeRuleSegment.getResetCycle());
        }
        return DigestUtil.md5Hex(codeUniqueKey.toString());
    }


    /**
     * 校验编码规则是否合法
     */
    private void validCodeRule(SysCodeRuleAddVo codeRuleAddVo) {
        List<SysCodeRuleSegment> segmentList = codeRuleAddVo.getSegmentList();
        if (CollUtil.isEmpty(segmentList)) {
            throw new ServiceException(AdminErrorCode.E16679);
        }
        Map<Integer, List<SysCodeRuleSegment>> segmentTypeMap = segmentList.stream().filter(segment -> segment.getSegmentType() != null)
                .collect(Collectors.groupingBy(SysCodeRuleSegment::getSegmentType));
        // 新增必须包含流水号或业务熵值的校验
        if (!segmentTypeMap.containsKey(CodeRuleTypeEnum.SERIAL.getValue()) && !segmentTypeMap.containsKey(CodeRuleTypeEnum.BUSINESS_ENTROPY.getValue())) {
            throw new ServiceException(AdminErrorCode.E16680);
        }
        segmentTypeMap.forEach((segmentType, segments) -> {
            if (CollUtil.size(segments) > 1) {
                if (CodeRuleTypeEnum.TIME_FINGER.getValue().equals(segmentType)) {
                    throw new ServiceException(AdminErrorCode.E16681);
                }
                if (CodeRuleTypeEnum.BUSINESS_ENTROPY.getValue().equals(segmentType)) {
                    throw new ServiceException(AdminErrorCode.E16682);
                }
                if (CodeRuleTypeEnum.DATE.getValue().equals(segmentType)) {
                    Map<String, List<SysCodeRuleSegment>> sementValueMap = segments.stream().collect(Collectors.groupingBy(SysCodeRuleSegment::getSegmentValue));
                    if (CollUtil.size(sementValueMap) != segments.size()) {
                        throw new ServiceException(AdminErrorCode.E16683);
                    }
                }
                if (CodeRuleTypeEnum.SERIAL.getValue().equals(segmentType)) {
                    Map<String, List<SysCodeRuleSegment>> sementValueMap = segments.stream().collect(Collectors.groupingBy(SysCodeRuleSegment::getSegmentValue));
                    sementValueMap.forEach((key, value) -> {
                        Map<Integer, List<SysCodeRuleSegment>> resetCycleMap = value.stream().collect(Collectors.groupingBy(SysCodeRuleSegment::getResetCycle));
                        resetCycleMap.forEach((resetCycle, resetCycleList) -> {
                            if (resetCycleList.size() > 1) {
                                throw new ServiceException(AdminErrorCode.E16684);
                            }
                        });
                    });
                }
            }
        });
    }

    /**
     * 修改
     *
     * @param updateVo 入参
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateCodeRule(SysCodeRuleAddVo updateVo) {
        SysCodeRuleBill oldData = baseMapper.selectById(updateVo.getBillId());
        if (ObjectUtil.isNull(oldData)) {
            return BaseResult.ofFail(AdminErrorCode.SELECTED_ENCODING_RULE_DOES_NOT_EXIST);
        }
        if (oldData.getIsBuildIn()) {
            return BaseResult.ofFail(AdminErrorCode.SYSTEM_PRESET_ENCODING_RULES_DO_NOT_SUPPORT_MODIFICATION);
        }

        // 校验编码规则是否合法
        validCodeRule(updateVo);
        // 校验预置编码是否存在 如不存在 提示
        MCodeRuleBill mCodeRuleBill = mCodeRuleService.getByModuleIdAndSysBillId(updateVo.getModuleId(), updateVo.getSysBillId());
        if (Objects.isNull(mCodeRuleBill)) {
            throw new ServiceException(AdminErrorCode.E16677);
        }
        String codeUniqueKey = generateCodeUniqueKey(updateVo);
        checkUniqueKey(updateVo, codeUniqueKey, oldData.getBillId());

        SecurityUserInfo user = SecurityUtil.getUser();

        SysCodeRuleBill sysCodeRuleBill = new SysCodeRuleBill();
        BeanUtil.copyProperties(updateVo, sysCodeRuleBill);
        sysCodeRuleBill.setUpdateBy(user.getUserId());
        sysCodeRuleBill.setUpdateTime(new Date());
        sysCodeRuleBill.setCodeUniqueKey(codeUniqueKey);
        int updated = baseMapper.updateById(sysCodeRuleBill);
        if (updated > 0) {
            // 先删除旧数据
            codeRuleSegmentService.deleteByBillIds(Lists.newArrayList(sysCodeRuleBill.getBillId()));
            for (SysCodeRuleSegment codeRuleSegment : updateVo.getSegmentList()) {
                codeRuleSegment.setBillId(sysCodeRuleBill.getBillId());
                codeRuleSegment.setTenantId(user.getTenantId());
                codeRuleSegment.setOrgId(user.getOrgId());
                codeRuleSegment.setUniqueSegmentKey(codeRuleSegmentService.buildUniqueSegmentKey(sysCodeRuleBill, codeRuleSegment));
            }
            // 保存新数据
            codeRuleSegmentService.saveBatch(updateVo.getSegmentList());
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 删除
     *
     * @param billIds id列表
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delCodeRule(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return BaseResult.ofFail(AdminErrorCode.PLEASE_SELECT_THE_DATA_THAT_NEEDS_TO_BE_DELETED);
        }
        List<SysCodeRuleBill> sysCodeRuleBills = baseMapper.selectByIds(billIds);
        if (sysCodeRuleBills.stream().anyMatch(SysCodeRuleBill::getIsBuildIn)) {
            return BaseResult.ofFail(AdminErrorCode.SYSTEM_PRESET_ENCODING_RULES_DO_NOT_SUPPORT_DELETION);
        }
        if (sysCodeRuleBills.stream().anyMatch(v -> EnableDisableEnum.ENABLE.getValue() == v.getIsEnabled())) {
            return BaseResult.ofFail(AdminErrorCode.ENABLED_ENCODING_RULES_DO_NOT_SUPPORT_DELETION);
        }

        List<MCodeRuleBill> mCodeRuleBill = mCodeRuleService.listByIds(billIds);
        if (CollUtil.isNotEmpty(mCodeRuleBill)) {
            return BaseResult.ofFail(AdminErrorCode.SYSTEM_PRESET_ENCODING_RULES_DO_NOT_SUPPORT_DELETION);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, List<SysCodeRuleBill>> listMap = sysCodeRuleBills.stream().collect(Collectors.groupingBy(SysCodeRuleBill::getSysBillId));
        listMap.forEach((sysBillId, sysCodeRuleBillList) -> {
            List<Long> delBillIds = sysCodeRuleBillList.stream().map(SysCodeRuleBill::getBillId).collect(Collectors.toList());
            Long moduleId = sysCodeRuleBillList.get(0).getModuleId();
            checkEnableCodeRuleCount(moduleId, sysBillId, user, delBillIds);
        });

        int deleted = baseMapper.logicBatchDelete(billIds);
        if (deleted > 0) {
            codeRuleSegmentService.deleteByBillIds(billIds);
        }
        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 启用禁用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (CollUtil.isNotEmpty(reqVo.getIdList()) && reqVo.getIdList().size() > 1) {
            return BaseResult.ofFail(AdminErrorCode.ENABLING_OR_DISABLING_OPERATIONS_DOES_NOT_SUPPORT_BATCH_OPERATIONS);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long billId = reqVo.getIdList().get(0);
        Integer status = reqVo.getStatus();
        MCodeRuleBill mCodeRuleBill = mCodeRuleService.getById(billId);
        if (Objects.nonNull(mCodeRuleBill)) {
            // 如果是启用 则禁用自定义编码规则
            if (EnableDisableEnum.ENABLE.getValue() == status) {
                Map<Long, Integer> sortMap = new HashMap<>();
                sortMap.put(mCodeRuleBill.getBillId(), 1);
                buildInDataRelateService.editRelatedStatus(status, sortMap, DataRelateTypeEnum.CODE_RULE_BILL);
                baseMapper.updateEnableCodeRule(billId, mCodeRuleBill.getSysBillId(), orgId, EnableDisableEnum.DISABLE.getValue());
            } else {
                checkEnableCodeRuleCount(mCodeRuleBill.getModuleId(), mCodeRuleBill.getSysBillId(), user, Lists.newArrayList(billId));
            }
        } else {
            SysCodeRuleBill oldData = baseMapper.selectById(billId);
            if (ObjectUtil.isNull(oldData)) {
                return BaseResult.ofFail(AdminErrorCode.SELECTED_ENCODING_RULE_DOES_NOT_EXIST);
            }

            // 启用时禁用组织内其他编码规则
            if (EnableDisableEnum.ENABLE.getValue() == status) {
                SysCodeRuleQueryVo queryVo = new SysCodeRuleQueryVo();
                queryVo.setSysBillIds(Lists.newArrayList(oldData.getSysBillId()));
                queryVo.setModuleId(oldData.getModuleId());
                queryVo.setOrgId(orgId);
                queryVo.setTenantId(user.getTenantId());
                Map<Long, Integer> sortMap = new HashMap<>();
                List<SysCodeRuleBill> buildCodeRuleBills = baseMapper.selectBuildInCodeRuleBill(queryVo);
                for (SysCodeRuleBill buildCodeRuleBill : buildCodeRuleBills) {
                    sortMap.put(buildCodeRuleBill.getBillId(), 1);
                }
                buildInDataRelateService.editRelatedStatus(EnableDisableEnum.DISABLE.getValue(), sortMap, DataRelateTypeEnum.CODE_RULE_BILL);
                baseMapper.updateEnableCodeRule(billId, oldData.getSysBillId(), orgId, status);
            } else {
                // 检测组织内是否存在启用的编码规则
                checkEnableCodeRuleCount(oldData.getModuleId(), oldData.getSysBillId(), user, Lists.newArrayList(billId));
                oldData.setIsEnabled(status);
                baseMapper.updateById(oldData);
            }
        }
        return BaseResult.ofSuccess();
    }

    private void checkEnableCodeRuleCount(Long moduleId, Long sysBillId, SecurityUserInfo user, List<Long> nonBillIds) {
        SysCodeRuleQueryVo queryVo = new SysCodeRuleQueryVo();
        queryVo.setSysBillIds(Lists.newArrayList(sysBillId));
        queryVo.setNonBillIds(nonBillIds);
        queryVo.setModuleId(moduleId);
        queryVo.setOrgId(user.getOrgId());
        queryVo.setTenantId(user.getTenantId());
        // 检测组织内是否存在启用的编码规则
        int codeRuleCount = baseMapper.getEnableCodeRuleCount(queryVo);
        if (codeRuleCount == 0) {
            throw new ServiceException(AdminErrorCode.E16686);
        }
    }


    /**
     * 生成编码并校验是否重复 若重复 重试3次  3次后还重复  则抛出异常
     * 如果org_id或tenantId为空，则从user信息中获取。
     *
     * @param paramVo 业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String getCodeAndValidRepeatSimple(GeneratorCodeParamVo paramVo) {
        if (paramVo.getOrgId() == null) {
            paramVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        if (paramVo.getTenantId() == null) {
            paramVo.setTenantId(SecurityUtil.getUser().getTenantId());
        }
        return getCodeAndValidRepeat(paramVo);
    }


    /**
     * 生成编码并校验是否重复 若重复 重试3次  3次后还重复  则抛出异常
     *
     * @param paramVo 业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String getCodeAndValidRepeat(GeneratorCodeParamVo paramVo) {
        return sysCodeRuleBillBeforeService.getCodeAndValidRepeat(paramVo);
    }


    /**
     * 生成编码并校验是否重复 若重复 重试3次  3次后还重复  则抛出异常
     *
     * @param paramVo 业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String getCodeAndValidRepeatOld(GeneratorCodeParamVo paramVo) {
        validParam(paramVo);
        Integer billType = paramVo.getBillTypeEnum().getValue();
        if (CharSequenceUtil.isNotBlank(paramVo.getBillCode())) {
            // 自定义编码直接校验是否重复
            selfService.validCodeRepeat(billType, paramVo.getBillCode(), paramVo.getTenantId(), paramVo.getOrgId());
            return paramVo.getBillCode();
        }
        String billCode = selfService.doGeneratorCode(selfService.getCodeRuleBill(paramVo.getRuleBillCodeEnum(), paramVo.getOrgId(), paramVo.getTenantId()), paramVo);
        try {
            selfService.validCodeRepeat(billType, billCode, paramVo.getTenantId(), paramVo.getOrgId());
        } catch (ServiceException e) {
            if (90021 == e.getResultCode().getCode() && paramVo.getRetryCount().get() < 2) {
                paramVo.getRetryCount().incrementAndGet();
                return selfService.getCodeAndValidRepeat(paramVo);
            } else {
                // 3次重试后若还是生成失败 则抛出异常
                if (paramVo.getRetryCount().get() == 2) {
                    throw new ServiceException(CommonErrorCode.CODE_RULE_HAS_LIMIT);
                }
                throw e;
            }
        }
        return billCode;
    }

    public void validParam(GeneratorCodeParamVo paramVo) {
        if (Objects.isNull(paramVo)
                || Objects.isNull(paramVo.getRuleBillCodeEnum())
                || Objects.isNull(paramVo.getBillTypeEnum())
                || Objects.isNull(paramVo.getBillId())
                || Objects.isNull(paramVo.getOrgId())
                || Objects.isNull(paramVo.getTenantId())) {
            throw new ServiceException(AdminErrorCode.E16687);
        }
    }

    /**
     * 获取编码规则数据
     *
     * @param billCodeEnum 单据代码枚举
     * @return 编码规则
     */
    public SysCodeRuleBill getCodeRuleBill(SysRuleBillCodeEnum billCodeEnum, Long orgId, Long tenantId) {
        SysRuleBill bill = sysRuleBillService.getByCodeEnum(billCodeEnum);
        if (Objects.isNull(bill)) {
            String sb = CommonErrorCode.BILL_RULE_WITHOUT_CONFIG.getMessage()
                    + StrPool.BRACKET_START
                    + billCodeEnum.getDesc() + StrPool.BRACKET_END;
            log.error("the bill rule not config {} {}", billCodeEnum, sb);
            throw new ServiceException(CommonErrorCode.BILL_RULE_WITHOUT_CONFIG, billCodeEnum.getDesc());
        }
        List<SysCodeRuleBill> codeRuleBills = selfService.getOrgCodeRuleBill(bill.getId(), orgId, tenantId);
        if (CollUtil.isEmpty(codeRuleBills)) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_NOT_CONFIG);
        }
        if (CollUtil.size(codeRuleBills) > 1) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_DUPLICATION);
        }
        return codeRuleBills.get(0);
    }

    /**
     * 获取本组织指定单据编码规则
     *
     * @param sysBillId 单据id
     * @param orgId     组织ID
     * @param tenantId  租户id
     * @return 编码规则
     */
    public List<SysCodeRuleBill> getOrgCodeRuleBill(Long sysBillId, Long orgId, Long tenantId) {
        SysCodeRuleQueryVo queryVo = new SysCodeRuleQueryVo();
        queryVo.setOrgId(orgId);
        queryVo.setTenantId(tenantId);
        return baseMapper.selectEnableRuleBillWithOrgId(sysBillId, orgId, queryVo);
    }


    /**
     * 生成编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param paramVo         业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String doGeneratorCode(SysCodeRuleBill sysCodeRuleBill, GeneratorCodeParamVo paramVo) {
        if (isNull(sysCodeRuleBill)) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_NOT_CONFIG);
        } else if (CollUtil.isEmpty(sysCodeRuleBill.getSegmentList())) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_CONFIG_ERROR);
        }
        try {
            RecordTimeUtil.task("生成编码时间统计");
            return selfService.generateBillBySegment(sysCodeRuleBill, paramVo);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("doGeneratorCode exception", e);
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR);
        } finally {
            RecordTimeUtil.printAndClear();
        }
    }


    /**
     * 根据编码规则生成单据编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param paramVo         业务单据参数
     * @return 编码
     */
    public String generateBillBySegment(SysCodeRuleBill sysCodeRuleBill, GeneratorCodeParamVo paramVo) {
        List<SysCodeRuleSegment> segmentList = sysCodeRuleBill.getSortSegmentList();
        StringBuilder code = new StringBuilder();
        Date currentDate = new Date();
        AtomicInteger index = new AtomicInteger(0);
        for (SysCodeRuleSegment codeRuleSegment : segmentList) {
            index.getAndIncrement();
            CodeRuleTypeEnum segmentType = CodeRuleTypeEnum.getEnumByValue(codeRuleSegment.getSegmentType());
            switch (segmentType) {
                case CONSTANT:
                    code.append(codeRuleSegment.getSegmentValue());
                    break;
                case DATE:
                    code.append(convertDateLevel(currentDate, CodeRuleDateLevelEnum.getEnumByValue(codeRuleSegment.getSegmentLevel())));
                    break;
                case SERIAL:
                    code.append(selfService.getNextSerial(sysCodeRuleBill, codeRuleSegment, Integer.parseInt(codeRuleSegment.getSegmentValue())));
                    break;
                case TIME_FINGER:
                    code.append(TimeFingerprintGenerator.generate(currentDate.getTime()));
                    break;
                case BUSINESS_ENTROPY:
                    code.append(SecureBusinessEntropy.generate(sysCodeRuleBill.getTenantId(), paramVo.getBillTypeEnum().getValue(), paramVo.getBillId()));
                    break;
                default:
                    break;
            }
            // 非末尾段 拼接分割符
            if (CharSequenceUtil.isNotBlank(codeRuleSegment.getSegmentSeparator()) && index.get() < segmentList.size()) {
                code.append(codeRuleSegment.getSegmentSeparator());
            }
        }
        return code.toString();
    }


    /**
     * 转换日期
     *
     * @param currentDate   当前日期
     * @param dateLevelEnum 日期级别
     * @return 转换后的日期
     */
    public String convertDateLevel(Date currentDate, CodeRuleDateLevelEnum dateLevelEnum) {
        if (CodeRuleDateLevelEnum.DAY.equals(dateLevelEnum)) {
            return String.valueOf(TimeFingerprintGenerator.calcDaysSince2000(currentDate));
        }
        return DateUtil.format(currentDate, DatePattern.createFormatter(dateLevelEnum.getDatePattern()));
    }


    /**
     * 获取流水号
     *
     * @param sysCodeRuleBill 单据编码规则
     * @param codeRuleSegment 单据本段流水号规则
     * @param numericLength   本段流水号长度
     * @return 流水号
     */
    public String getNextSerial(SysCodeRuleBill sysCodeRuleBill, SysCodeRuleSegment codeRuleSegment, Integer numericLength) {
        Long billId = sysCodeRuleBill.getBillId();
        Long orgId = sysCodeRuleBill.getOrgId();
        String codeLockKey = String.format(CommonCachePrefix.CODE_LOCK, orgId, billId);
        boolean tryLock = RedissonUtil.tryLock(codeLockKey, NumberConstants.THREE, NumberConstants.FIVE, TimeUnit.SECONDS);
        if (!tryLock) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_GET_BUSYING);
        }
        long lockLogicStartTime = System.currentTimeMillis();
        long lockLogicCost;
        try {
            return selfService.allocateNextSerial(sysCodeRuleBill, codeRuleSegment, numericLength);
        } finally {
            lockLogicCost = System.currentTimeMillis() - lockLogicStartTime;
            RedissonUtil.unlock(codeLockKey);
            log.info("编码规则流水号锁内执行耗时，lockKey={}，orgId={}，billId={}，uniqueSegmentKey={}，cost={}ms",
                    codeLockKey, orgId, billId, codeRuleSegment.getUniqueSegmentKey(), lockLogicCost);
        }
    }


    /**
     * 独立事务占用流水号，允许外层业务回滚后产生跳号；调用前必须持有编码锁
     *
     * @param sysCodeRuleBill 单据编码规则
     * @param codeRuleSegment 单据本段流水号规则
     * @param numericLength   本段流水号长度
     * @return 流水号
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public String allocateNextSerial(SysCodeRuleBill sysCodeRuleBill, SysCodeRuleSegment codeRuleSegment, Integer numericLength) {
        SysCodeRuleHistory codeRuleHistory = codeRuleHistoryService.getCodeRuleHistoryIfAbsent(sysCodeRuleBill, codeRuleSegment);
        judgeResetSerial(codeRuleSegment, codeRuleHistory);
        Long lastNumberBefore = codeRuleHistory.getLastNumber();
        AtomicLong currentNumber = new AtomicLong(lastNumberBefore);
        currentNumber.incrementAndGet();
        // 本次流水号
        String finalCurrentSerialNumber;
        // 判断是否超过当前设置位数最大值 溢出后按36进制处理
        if (currentNumber.get() <= DecimalToBase36.get10MaxNumber(numericLength)) {
            finalCurrentSerialNumber = DecimalToBase36.decimalFillZero(currentNumber.get(), numericLength);
        } else {
            // 36进制最大值判断
            if (currentNumber.get() > DecimalToBase36.getMaxValueAsDecimal(numericLength).intValue()) {
                throw new ServiceException(CommonErrorCode.CODE_RULE_HAS_LIMIT);
            }
            // 溢出处理
            finalCurrentSerialNumber = getNextBase36Number(currentNumber, numericLength);
        }
        codeRuleHistory.setLastNumber(currentNumber.get());
        codeRuleHistory.setLastSerialNumber(finalCurrentSerialNumber);
        codeRuleHistoryService.saveOrUpdateCodeHistory(codeRuleHistory);
        return finalCurrentSerialNumber;
    }


    /**
     * 判断是否需要重置流水号
     *
     * @param codeRuleSegment 单据本段流水号规则
     * @param codeRuleHistory 单据编码历史
     */
    public void judgeResetSerial(SysCodeRuleSegment codeRuleSegment, SysCodeRuleHistory codeRuleHistory) {
        if (!CodeRuleTypeEnum.SERIAL.equals(CodeRuleTypeEnum.getEnumByValue(codeRuleSegment.getSegmentType()))) {
            return;
        }
        CodeRuleDateLevelEnum segmentLevel = CodeRuleDateLevelEnum.getEnumByValue(codeRuleSegment.getSegmentLevel());
        if (CodeRuleDateLevelEnum.DAY.equals(segmentLevel) || CodeRuleDateLevelEnum.YEAR_MOUTH_DAY.equals(segmentLevel)) {
            return;
        }
        Date lastUseTime = codeRuleHistory.getUpdateTime();
        Date currentDate = new Date();
        if (Objects.isNull(codeRuleHistory.getUpdateTime())) {
            codeRuleHistory.setUpdateTime(currentDate);
        }
        CodeRuleResetCycleEnum resetCycle = CodeRuleResetCycleEnum.getEnumByValue(codeRuleSegment.getResetCycle());
        switch (resetCycle) {
            case EVERY_DAY -> {
                if (DateUtil.isSameDay(currentDate, lastUseTime)) {
                    return;
                }
                codeRuleHistory.init(currentDate);
            }
            case EVERY_WEEK -> {
                if (DateUtil.isSameWeek(currentDate, lastUseTime, true)) {
                    return;
                }
                codeRuleHistory.init(currentDate);
            }
            case EVERY_MOUTH -> {
                if (DateUtil.isSameMonth(currentDate, lastUseTime)) {
                    return;
                }
                codeRuleHistory.init(currentDate);
            }
            case EVERY_QUARTER -> {
                if (Objects.equals(DateUtil.yearAndQuarter(currentDate), DateUtil.yearAndQuarter(lastUseTime))) {
                    return;
                }
                codeRuleHistory.init(currentDate);
            }
            case EVERY_YEAR -> {
                if (Objects.equals(DateUtil.year(currentDate), DateUtil.year(lastUseTime))) {
                    return;
                }
                codeRuleHistory.init(currentDate);
            }
            default -> {
            }
        }

    }

    public String getNextBase36Number(AtomicLong nextNumber, Integer numericLength) {
        String base36 = DecimalToBase36.decimalToBase36(nextNumber.intValue(), numericLength);
        if (CharSequenceUtil.isNumeric(base36)) {
            nextNumber.addAndGet(1);
            return getNextBase36Number(nextNumber, numericLength);
        }
        return base36;
    }


    /**
     * 生成分类编码
     *
     * @param module 分类名称
     * @param orgId  组织id
     * @return 分类编码
     */
    public String generateCategoryCode(ModuleEnum module, Long orgId) {
        int i = 1;
        String code = baseMapper.getMaxCode(module.getTableName(), module.getObjType(), orgId);
        if (CharSequenceUtil.isNotBlank(code)) {
            String[] split = code.split("-");
            int count = Integer.parseInt(split[1]);
            i = ++count;
        }
        code = module.getPrefix() + StrPool.DASHED + String.format("%0" + NumberConstants.FIVE + "d", i);
        return code;
    }


    /**
     * 校验单据编码是否存在
     *
     * @param billType 单据类型
     * @param billCode 单据编码
     * @param orgId    组织id
     */
    public void validCodeRepeat(Integer billType, String billCode, Long tenantId, Long orgId) {
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billType);
        if (Objects.isNull(billTypeEnum)) {
            throw new ServiceException(AdminErrorCode.E16688);
        }
        BizOrderSourceMappingEnum orderSourceMappingEnum = BizOrderSourceMappingEnum.getByBillTypeEnum(billTypeEnum);
        if (Objects.isNull(orderSourceMappingEnum)) {
            throw new ServiceException(AdminErrorCode.E16689);
        }
        String tableName = orderSourceMappingEnum.getTableName();
        String codeColumnName = orderSourceMappingEnum.getCodeColumnName();
        String typeColumnName = orderSourceMappingEnum.getBillTypeColumnName();
        // 这里要求所有表都要有tenant_id、org_id字段
        boolean exist;
        if (CharSequenceUtil.isNotBlank(typeColumnName)) {
            exist = baseMapper.validCodeRepeatWithBillType(tableName, codeColumnName, billCode, typeColumnName, orderSourceMappingEnum.getBillTypeColumnValue(), tenantId, orgId) > 0;
        } else {
            exist = baseMapper.validCodeRepeat(tableName, codeColumnName, billCode, tenantId, orgId) > 0;
        }
        if (exist) {
            throw new ServiceException(CommonErrorCode.BILL_RULE_HAS_EXISTS);
        }
    }


    /**
     * 查询单据已有编码
     *
     * @param billType 单据类型
     * @param orgId    组织id
     * @param tenantId 租户ID
     */
    public Set<String> getBillCodes(Integer billType, Long tenantId, Long orgId) {
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billType);
        if (Objects.isNull(billTypeEnum)) {
            throw new ServiceException(AdminErrorCode.E16688);
        }
        BizOrderSourceMappingEnum orderSourceMappingEnum = BizOrderSourceMappingEnum.getByBillTypeEnum(billTypeEnum);
        if (Objects.isNull(orderSourceMappingEnum)) {
            throw new ServiceException(AdminErrorCode.E16689);
        }
        String tableName = orderSourceMappingEnum.getTableName();
        String codeColumnName = orderSourceMappingEnum.getCodeColumnName();
        String typeColumnName = orderSourceMappingEnum.getBillTypeColumnName();
        // 这里要求所有表都要有tenant_id、org_id字段
        Set<String> codeSet;
        if (CharSequenceUtil.isNotBlank(typeColumnName)) {
            codeSet = baseMapper.getBillCodeSetWithBillType(tableName, codeColumnName, typeColumnName, orderSourceMappingEnum.getBillTypeColumnValue(), tenantId, orgId);
        } else {
            codeSet = baseMapper.getBillCodeSet(tableName, codeColumnName, tenantId, orgId);
        }
        return codeSet;
    }


    /**
     * 计算编码规则分段key
     *
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean setUniqueSegmentKey() {
        List<SysCodeRuleBill> codeRuleBills = baseMapper.getAllCodeRule();
        if (CollUtil.isEmpty(codeRuleBills)) {
            return false;
        }
        List<SysCodeRuleHistory> allHistory = codeRuleHistoryService.getAllHistory();
        if (CollUtil.isNotEmpty(allHistory)) {
            for (SysCodeRuleHistory codeRuleHistory : allHistory) {
                codeRuleHistory.setId(IdWorker.getId());
            }
            codeRuleHistoryService.updateBatchByRecordId(allHistory);
        }

        Map<String, SysCodeRuleHistory> historyMap = allHistory.stream().collect(Collectors.toMap(SysCodeRuleHistory::getOrgKey, Function.identity()));
        List<SysCodeRuleSegment> codeRuleSegments = new ArrayList<>();
        List<SysCodeRuleHistory> historyList = new ArrayList<>();
        List<SysCodeRuleBill> codeRules = new ArrayList<>();
        for (SysCodeRuleBill codeRuleBill : codeRuleBills) {
            List<SysCodeRuleSegment> segmentList = codeRuleBill.getSortSegmentList();
            if (CollUtil.isEmpty(segmentList)) {
                continue;
            }
            SysCodeRuleAddVo ruleAddVo = BeanUtil.copyProperties(codeRuleBill, SysCodeRuleAddVo.class);
            ruleAddVo.setSegmentList(segmentList);
            String codeUniqueKey = generateCodeUniqueKey(ruleAddVo);
            codeRuleBill.setCodeUniqueKey(codeUniqueKey);
            codeRules.add(codeRuleBill);
            List<SysCodeRuleSegment> sysCodeRuleSegments = BeanUtil.copyToList(segmentList, SysCodeRuleSegment.class);
            for (SysCodeRuleSegment codeRuleSegment : sysCodeRuleSegments) {
                String newUniqueSegmentKey;
                String oldUniqueSegmentKey = codeRuleSegment.getUniqueSegmentKey();
                newUniqueSegmentKey = codeRuleSegmentService.buildUniqueSegmentKey(codeRuleBill, codeRuleSegment);
                codeRuleSegment.setUniqueSegmentKey(newUniqueSegmentKey);
                codeRuleSegments.add(codeRuleSegment);
                SysCodeRuleHistory sysCodeRuleHistory = historyMap.get(codeRuleSegment.getOrgId() + "_" + codeRuleSegment.getTenantId() + "_" + oldUniqueSegmentKey);
                if (sysCodeRuleHistory != null) {
                    sysCodeRuleHistory.setUpdateTime(new Date());
                    sysCodeRuleHistory.setUniqueSegmentKey(newUniqueSegmentKey);
                    historyList.add(sysCodeRuleHistory);
                }
            }
        }

        if (CollUtil.isNotEmpty(historyList)) {
            codeRuleHistoryService.setUniqueSegmentKey(historyList);
        }
        if (CollUtil.isNotEmpty(codeRules)) {
            updateBatchById(codeRules);
        }
        if (CollUtil.isNotEmpty(codeRuleSegments)) {
            List<List<SysCodeRuleSegment>> split = CollUtil.split(codeRuleSegments, NumberConstants.ONE_THOUSAND);
            split.forEach(baseMapper::setUniqueSegmentKey);
        }
        setBuildUniqueSegmentKey();
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean setBuildUniqueSegmentKey() {
        List<SysCodeRuleBill> codeRuleBills = baseMapper.getAllBuildInCodeRule();
        if (CollUtil.isEmpty(codeRuleBills)) {
            return false;
        }
        List<SysCodeRuleHistory> allHistory = codeRuleHistoryService.getAllHistory();
        Map<String, List<SysCodeRuleHistory>> historyMap = allHistory.stream().collect(Collectors.groupingBy(SysCodeRuleHistory::getUniqueSegmentKey));
        List<MCodeRuleSegment> mCodeRuleSegments = new ArrayList<>();
        List<MCodeRuleBill> mCodeRules = new ArrayList<>();
        List<SysCodeRuleHistory> historyList = new ArrayList<>();
        for (SysCodeRuleBill codeRuleBill : codeRuleBills) {
            List<SysCodeRuleSegment> segmentList = codeRuleBill.getSortSegmentList();
            if (CollUtil.isEmpty(segmentList)) {
                continue;
            }
            SysCodeRuleAddVo ruleAddVo = BeanUtil.copyProperties(codeRuleBill, SysCodeRuleAddVo.class);
            ruleAddVo.setSegmentList(segmentList);
            String codeUniqueKey = generateCodeUniqueKey(ruleAddVo);
            codeRuleBill.setCodeUniqueKey(codeUniqueKey);
            MCodeRuleBill mCodeRuleBill = BeanUtil.copyProperties(codeRuleBill, MCodeRuleBill.class);
            mCodeRules.add(mCodeRuleBill);
            List<SysCodeRuleSegment> sysCodeRuleSegments = BeanUtil.copyToList(segmentList, SysCodeRuleSegment.class);
            for (SysCodeRuleSegment codeRuleSegment : sysCodeRuleSegments) {
                String newUniqueSegmentKey;
                String oldUniqueSegmentKey = codeRuleSegment.getUniqueSegmentKey();
                MCodeRuleSegment mCodeRuleSegment = BeanUtil.copyProperties(codeRuleSegment, MCodeRuleSegment.class);
                newUniqueSegmentKey = mCodeRuleSegmentService.buildUniqueSegmentKey(mCodeRuleBill, mCodeRuleSegment);
                mCodeRuleSegment.setUniqueSegmentKey(newUniqueSegmentKey);
                mCodeRuleSegments.add(mCodeRuleSegment);

                if (CodeRuleTypeEnum.SERIAL.getValue().equals(codeRuleSegment.getSegmentType())) {
                    List<SysCodeRuleHistory> sysCodeRuleHistoryList = historyMap.getOrDefault(oldUniqueSegmentKey, new ArrayList<>());
                    for (SysCodeRuleHistory codeRuleHistory : sysCodeRuleHistoryList) {
                        codeRuleHistory.setUpdateTime(new Date());
                        codeRuleHistory.setUniqueSegmentKey(newUniqueSegmentKey);
                        historyList.add(codeRuleHistory);
                    }
                }
            }
        }

        if (CollUtil.isNotEmpty(historyList)) {
            codeRuleHistoryService.setUniqueSegmentKey(historyList);
        }
        if (CollUtil.isNotEmpty(mCodeRules)) {
            mCodeRuleService.updateBatchById(mCodeRules);
        }
        if (CollUtil.isNotEmpty(mCodeRuleSegments)) {
            mCodeRuleSegmentService.updateBatchById(mCodeRuleSegments);
        }
        return true;
    }

}




