package com.huake.erp.system.service.rule;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.model.system.enums.CodeRuleDateLevelEnum;
import com.huake.erp.model.system.enums.CodeRuleTypeEnum;
import com.huake.erp.model.system.util.SecureBusinessEntropy;
import com.huake.erp.model.system.util.TimeFingerprintGenerator;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.system.dao.SysCodeRuleBillMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static java.util.Objects.isNull;

/**
 * 编码规则生成服务
 *
 * @author xiaokang
 * @since 2025-07-16
 */
@Slf4j
@Service(value = "sysCodeRuleBillBeforeService")
public class SysCodeRuleBillBeforeService extends ServiceImpl<SysCodeRuleBillMapper, SysCodeRuleBill> {

    @Resource
    private SysCodeRuleBillBeforeService selfService;

    @Resource
    @Lazy
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 生成编码并校验是否重复 若重复 重试3次  3次后还重复  则抛出异常
     *
     * @param paramVo 业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String getCodeAndValidRepeat(GeneratorCodeParamVo paramVo) {
        codeRuleBillService.validParam(paramVo);
        Integer billType = paramVo.getBillTypeEnum().getValue();
        if (CharSequenceUtil.isNotBlank(paramVo.getBillCode())) {
            // 自定义编码直接校验是否重复
            codeRuleBillService.validCodeRepeat(billType, paramVo.getBillCode(), paramVo.getTenantId(), paramVo.getOrgId());
            return paramVo.getBillCode();
        }
        SysCodeRuleBill codeRuleBill = codeRuleBillService.getCodeRuleBill(paramVo.getRuleBillCodeEnum(), paramVo.getOrgId(), paramVo.getTenantId());
        Set<String> codes = codeRuleBillService.getBillCodes(billType, paramVo.getTenantId(), paramVo.getOrgId());
        String billCode = selfService.doGeneratorCode(codeRuleBill, codes, paramVo);
        try {
            codeRuleBillService.validCodeRepeat(billType, billCode, paramVo.getTenantId(), paramVo.getOrgId());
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


    /**
     * 生成编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param paramVo         业务单据参数
     * @return 编码
     */
    @Transactional(rollbackFor = Exception.class)
    public String doGeneratorCode(SysCodeRuleBill sysCodeRuleBill, Set<String> codes, GeneratorCodeParamVo paramVo) {
        if (isNull(sysCodeRuleBill)) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_NOT_CONFIG);
        } else if (CollUtil.isEmpty(sysCodeRuleBill.getSegmentList())) {
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_CONFIG_ERROR);
        }
        try {
            return selfService.generateBillBySegment(sysCodeRuleBill, codes, paramVo);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("doGeneratorCode exception", e);
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR);
        }
    }


    /**
     * 根据编码规则生成单据编码
     *
     * @param sysCodeRuleBill 编码规则
     * @param paramVo         业务单据参数
     * @return 编码
     */
    public String generateBillBySegment(SysCodeRuleBill sysCodeRuleBill, Set<String> codes, GeneratorCodeParamVo paramVo) {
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
                    code.append(codeRuleBillService.convertDateLevel(currentDate, CodeRuleDateLevelEnum.getEnumByValue(codeRuleSegment.getSegmentLevel())));
                    break;
                case SERIAL:
                    code.append(codeRuleBillService.getNextSerial(sysCodeRuleBill, codeRuleSegment, Integer.parseInt(codeRuleSegment.getSegmentValue())));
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
        if (codes.contains(code.toString())) {
            return selfService.generateBillBySegment(sysCodeRuleBill, codes, paramVo);
        }
        return code.toString();
    }


}




