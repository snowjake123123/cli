package com.huake.erp.business.util;

import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.vo.req.BizDomesticCostImportVo;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-10-11
 */
@Component
public class BizDomesticCostImportValidUtil extends ExcelImportValidUtil<BizDomesticCostImportVo> {


    @Override
    public BaseResult<Object> valid(BizDomesticCostImportVo data) {
        StringBuilder msg = new StringBuilder();
        //非空校验
        if (CharSequenceUtil.isBlank(data.getOrderCode())) {
            msg.append("单据编号不能为空");
            return BaseResult.ofFail(CommonErrorCode.DOCUMENT_NUMBER_CANNOT_BE_EMPTY);
        }

        //费用名称
        if (CharSequenceUtil.isNotBlank(data.getCostName())) {
            String costName = data.getCostName();
            if (CharSequenceUtil.containsBlank(costName) && Validator.isChinese(costName)) {
                costName = CharSequenceUtil.cleanBlank(data.getCostName());
                data.setCostName(costName);
            }
        }


        //付费方式
        if (CharSequenceUtil.isNotBlank(data.getPaymentMethodName())) {
            String paymentMethodName = data.getPaymentMethodName();
            if (CharSequenceUtil.containsBlank(paymentMethodName) && Validator.isChinese(paymentMethodName)) {
                paymentMethodName = CharSequenceUtil.cleanBlank(data.getPaymentMethodName());
                data.setPaymentMethodName(paymentMethodName);
            }
        }

        //金额
        if (CharSequenceUtil.isNotBlank(data.getCostAmount())) {
            try {
                BigDecimal costAmount = new BigDecimal(data.getCostAmount());
            } catch (Exception e) {
                msg.append("金额有误！");
            }
        }


        validStr(data.getRemark(), "备注", ExcelImportValidUtil.LENGTH_100, msg);
        if (msg.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.importFail(msg.toString());
    }


    /**
     * 字符串类型参数的长度校验
     *
     * @param value      待校验的字符串
     * @param colName    带校验的参数名
     * @param length     限制长度
     * @param strBuilder 异常信息记录str
     * @return 校验结果
     */
    private boolean validStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> result = validLength(value, colName, length);
        if (!result.isSuccess()) {
            strBuilder.append(result.getMsg());
        }
        return result.isSuccess();
    }
}
