package com.huake.erp.system.service.rule;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleHistory;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.model.system.enums.CodeRuleDateLevelEnum;
import com.huake.erp.model.system.enums.CodeRuleTypeEnum;
import com.huake.erp.model.system.util.DecimalToBase36;
import com.huake.erp.model.system.util.SecureBusinessEntropy;
import com.huake.erp.model.system.util.TimeFingerprintGenerator;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.system.dao.SysCodeRuleBillMapper;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;

/**
 * 批量生成编码规则服务类
 *
 * @author xiaokang
 * @since 2025-06-20
 */
@Slf4j
@Service(value = "batchGetCodeService")
public class BatchGetCodeService extends ServiceImpl<SysCodeRuleBillMapper, SysCodeRuleBill> {

    @Resource
    private BatchGetCodeService selfService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private SysCodeRuleHistoryService codeRuleHistoryService;


    /**
     * 批量生成编码后再校验是否重复
     *
     * @param paramVo 业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public Set<BizBillIdAndBillCode> batchGetCodeThenValidRepeat(BatchGeneratorCodeParamVo paramVo) {
        RecordTimeUtil.task("批量生成编码时间统计");
        RecordTimeUtil.start("getCodeRuleBill");
        validBatchParam(paramVo);
        SysCodeRuleBill codeRuleBill = codeRuleBillService.getCodeRuleBill(paramVo.getRuleBillCodeEnum(), paramVo.getOrgId(), paramVo.getTenantId());
        if (isNull(codeRuleBill)) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_NOT_CONFIG);
        } else if (CollUtil.isEmpty(codeRuleBill.getSegmentList())) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_CONFIG_ERROR);
        }
        RecordTimeUtil.stop();
        try {
            Set<String> codes = codeRuleBillService.getBillCodes(paramVo.getBillTypeEnum().getValue(), paramVo.getTenantId(), paramVo.getOrgId());
            Set<BizBillIdAndBillCode> billIdAndBillCodes = selfService.doBatchGeneratorCode(codeRuleBill, codes, paramVo);
            RecordTimeUtil.start("validCodeRepeat");
            selfService.validCodeRepeat(paramVo, billIdAndBillCodes);
            RecordTimeUtil.stop();
            return billIdAndBillCodes;
        } finally {
            RecordTimeUtil.printAndClear();
        }
    }


    /**
     * 批量校验单据编码是否存在
     *
     * @param paramVo            单据参数
     * @param billIdAndBillCodes 单据编码
     */
    public void validCodeRepeat(BatchGeneratorCodeParamVo paramVo, Set<BizBillIdAndBillCode> billIdAndBillCodes) {
        if (CollUtil.isEmpty(billIdAndBillCodes)) {
            return;
        }
        Integer billType = paramVo.getBillTypeEnum().getValue();
        Long tenantId = paramVo.getTenantId();
        Long orgId = paramVo.getOrgId();
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billType);
        if (Objects.isNull(billTypeEnum)) {
            throw new ServiceException(AdminErrorCode.E16688);
        }
        BizOrderSourceMappingEnum orderSourceMappingEnum = BizOrderSourceMappingEnum.getByBillTypeEnum(billTypeEnum);
        if (Objects.isNull(orderSourceMappingEnum)) {
            throw new ServiceException(AdminErrorCode.E16689);
        }
        Class<?> objClass = orderSourceMappingEnum.getObjClass();
        TableName annotation = objClass.getAnnotation(TableName.class);
        String tableName = annotation.value();
        String codeColumnName = orderSourceMappingEnum.getCodeColumnName();
        String typeColumnName = orderSourceMappingEnum.getBillTypeColumnName();
        Set<String> codes = billIdAndBillCodes.stream().map(BizBillIdAndBillCode::getBillCode).collect(Collectors.toSet());
        // 这里要求所有表都要有tenant_id、org_id字段
        boolean exist;
        if (CharSequenceUtil.isNotBlank(typeColumnName)) {
            exist = baseMapper.batchValidCodeRepeatWithBillType(tableName, codeColumnName, codes, typeColumnName, orderSourceMappingEnum.getBillTypeColumnValue(), tenantId, orgId) > 0;
        } else {
            exist = baseMapper.batchValidCodeRepeat(tableName, codeColumnName, codes, tenantId, orgId) > 0;
        }
        if (exist) {
            throw new ServiceException(CommonErrorCode.BILL_RULE_HAS_EXISTS);
        }
    }


    private void validBatchParam(BatchGeneratorCodeParamVo paramVo) {
        if (Objects.isNull(paramVo)
                || Objects.isNull(paramVo.getRuleBillCodeEnum())
                || Objects.isNull(paramVo.getBillTypeEnum())
                || CollUtil.isEmpty(paramVo.getBillIdAndBillCodes())
                || Objects.isNull(paramVo.getOrgId())
                || Objects.isNull(paramVo.getTenantId())) {
            throw new ServiceException(AdminErrorCode.E16693);
        }
        Map<Long, List<BizBillIdAndBillCode>> listMap = paramVo.getBillIdAndBillCodes().stream().collect(Collectors.groupingBy(BizBillIdAndBillCode::getBillId));
        listMap.forEach((k, v) -> {
            if (v.size() > 1) {
                log.error("批量生成编码参数错误，存在重复的单据ID {} CODE = {}", k, v);
                throw new ServiceException(AdminErrorCode.E16694);
            }
        });
    }


    /**
     * 生成编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param paramVo         业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public Set<BizBillIdAndBillCode> doBatchGeneratorCode(SysCodeRuleBill sysCodeRuleBill, Set<String> codes, BatchGeneratorCodeParamVo paramVo) {
        try {
            List<SysCodeRuleSegment> segmentList = sysCodeRuleBill.getSortSegmentList();
            List<SysCodeRuleSegment> serialRuleSegments = segmentList.stream().filter(segment -> CodeRuleTypeEnum.SERIAL.getValue().equals(segment.getSegmentType())).collect(Collectors.toList());
            Set<BizBillIdAndBillCode> billIdAndBillCodes = paramVo.getBillIdAndBillCodes();
            // 有序列号
            if (CollUtil.isNotEmpty(serialRuleSegments)) {
                // 如果流水号满足本次批量生成数量，直接生成
                Long billId = sysCodeRuleBill.getBillId();
                Long orgId = sysCodeRuleBill.getOrgId();
                String codeLockKey = String.format(CommonCachePrefix.CODE_LOCK, orgId, billId);
                boolean locked = false;
                long lockLogicStartTime = 0L;
                long lockLogicCost;
                // 获取锁
                try {
                    getLock(codeLockKey);
                    locked = true;
                    lockLogicStartTime = System.currentTimeMillis();
                    // 能走到这 就说明拿到了锁
                    List<SysCodeRuleHistory> codeRuleHistoryList = codeRuleHistoryService.getSysCodeRuleHistoriesIfAbsent(sysCodeRuleBill);
                    // 分别判断每段流水号 本批次数量生成最大值会不会溢出
                    for (SysCodeRuleSegment ruleSegment : serialRuleSegments) {
                        SysCodeRuleHistory codeRuleHistory = codeRuleHistoryList.stream().filter(v -> v.getUniqueSegmentKey().equals(ruleSegment.getUniqueSegmentKey())).findFirst().orElse(null);
                        if (Objects.isNull(codeRuleHistory)) {
                            log.error("doBatchGeneratorCode error codeRuleHistory is null sysCodeRuleBill = {}", sysCodeRuleBill);
                            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_CONFIG_ERROR);
                        }
                        Long lastNumber = codeRuleHistory.getLastNumber();
                        long maxNumber = DecimalToBase36.getMaxValueAsDecimal(Integer.parseInt(ruleSegment.getSegmentValue())).longValue();
                        if (lastNumber + billIdAndBillCodes.size() > maxNumber) {
                            throw new ServiceException(CommonErrorCode.CODE_RULE_WILL_LIMIT);
                        }
                    }
                    for (BizBillIdAndBillCode bill : billIdAndBillCodes) {
                        generateBillBySegment(bill, sysCodeRuleBill, sysCodeRuleBill.getSortSegmentList(), codes, paramVo);
                    }
                } finally {
                    if (locked) {
                        lockLogicCost = System.currentTimeMillis() - lockLogicStartTime;
                        RedissonUtil.unlock(codeLockKey);
                        log.info("批量编码规则流水号锁内执行耗时，lockKey={}，orgId={}，billId={}，batchSize={}，cost={}ms",
                                codeLockKey, orgId, billId, billIdAndBillCodes.size(), lockLogicCost);
                    }
                }
            } else {
                RecordTimeUtil.start("doBatchGeneratorCode-WithOut-Serial");
                // 无序列号直接生成
                GeneratorCodeParamVo codeParamVo = BeanUtil.copyProperties(paramVo, GeneratorCodeParamVo.class);
                for (BizBillIdAndBillCode bill : billIdAndBillCodes) {
                    codeParamVo.setBillCode(bill.getBillCode());
                    codeParamVo.setBillId(bill.getBillId());
                    bill.setBillCode(codeRuleBillService.generateBillBySegment(sysCodeRuleBill, codeParamVo));
                }
                RecordTimeUtil.stop();
            }
            return billIdAndBillCodes;
        } catch (Exception e) {
            log.error("doBatchGeneratorCode exception", e);
            throw e;
        }
    }

    private void getLock(String codeLockKey) {
        boolean tryLock = RedissonUtil.tryLock(codeLockKey, NumberConstants.TWENTY_FIVE, TimeUnit.SECONDS);
        if (!tryLock) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_GET_BUSYING);
        }
    }


    /**
     * 根据编码规则生成单据编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param segmentList         编码规则分段信息
     * @param paramVo             业务单据参数
     */
    public void generateBillBySegment(BizBillIdAndBillCode bill,
                                      SysCodeRuleBill sysCodeRuleBill,
                                      List<SysCodeRuleSegment> segmentList,
                                      Set<String> codes,
                                      BatchGeneratorCodeParamVo paramVo) {
        StringBuilder codeBuff = new StringBuilder();
        Date currentDate = new Date();
        AtomicInteger index = new AtomicInteger(0);
        for (SysCodeRuleSegment codeRuleSegment : segmentList) {
            index.getAndIncrement();
            CodeRuleTypeEnum segmentType = CodeRuleTypeEnum.getEnumByValue(codeRuleSegment.getSegmentType());
            switch (segmentType) {
                case CONSTANT:
                    codeBuff.append(codeRuleSegment.getSegmentValue());
                    break;
                case DATE:
                    codeBuff.append(codeRuleBillService.convertDateLevel(currentDate, CodeRuleDateLevelEnum.getEnumByValue(codeRuleSegment.getSegmentLevel())));
                    break;
                case SERIAL:
                    // 批量生成外层已持有编码锁，这里只占用流水号。
                    codeBuff.append(codeRuleBillService.allocateNextSerial(sysCodeRuleBill, codeRuleSegment, Integer.parseInt(codeRuleSegment.getSegmentValue())));
                    break;
                case TIME_FINGER:
                    codeBuff.append(TimeFingerprintGenerator.generate(currentDate.getTime()));
                    break;
                case BUSINESS_ENTROPY:
                    codeBuff.append(SecureBusinessEntropy.generate(paramVo.getTenantId(), paramVo.getBillTypeEnum().getValue(), bill.getBillId()));
                    break;
                default:
                    break;
            }
            // 非末尾段 拼接分割符
            if (CharSequenceUtil.isNotBlank(codeRuleSegment.getSegmentSeparator()) && index.get() < segmentList.size()) {
                codeBuff.append(codeRuleSegment.getSegmentSeparator());
            }
        }
        if (codes.contains(codeBuff.toString())) {
            generateBillBySegment(bill, sysCodeRuleBill, segmentList, codes, paramVo);
        } else {
            bill.setBillCode(codeBuff.toString());
        }
    }

}




