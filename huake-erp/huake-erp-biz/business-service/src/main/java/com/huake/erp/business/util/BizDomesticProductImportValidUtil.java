package com.huake.erp.business.util;

import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.business.vo.req.BizDomesticProductImportVo;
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
public class BizDomesticProductImportValidUtil extends ExcelImportValidUtil<BizDomesticProductImportVo> {


    @Override
    public BaseResult<Object> valid(BizDomesticProductImportVo data) {
        StringBuilder msg = new StringBuilder();
        //非空校验
        if (CharSequenceUtil.isBlank(data.getOrderCode()) || CharSequenceUtil.isBlank(data.getPdCode())
                || CharSequenceUtil.isBlank(data.getPdCnName()) || CharSequenceUtil.isBlank(data.getPdCnModel())
                || CharSequenceUtil.isBlank(data.getSpecsCnName()) || CharSequenceUtil.isBlank(data.getCount())
                || CharSequenceUtil.isBlank(data.getMeterUnitName()) || CharSequenceUtil.isBlank(data.getUnitPrice())
                || CharSequenceUtil.isBlank(data.getOrderAmount())) {
            msg.append("请输入必填项");
            return BaseResult.ofFail(CommonErrorCode.PLEASE_ENTER_THE_REQUIRED_FIELDS);
        }

        //编码规则长度校验
        if (CharSequenceUtil.isNotBlank(data.getOrderCode())) {
            String orderCode = data.getOrderCode();
            //判断编码规则是否包含中文，若包含，则长度限制为20
            if (Validator.hasChinese(orderCode)) {
                validStr(data.getOrderCode(), "单据编号", ExcelImportValidUtil.LENGTH_20, msg);
            } else {
                validStr(data.getOrderCode(), "单据编号", ExcelImportValidUtil.LENGTH_50, msg);
            }
        }


        String pdCode = data.getPdCode();
        //判断编码规则是否包含中文，若包含，则长度限制为20
        if (Validator.hasChinese(pdCode)) {
            validStr(data.getPdCode(), "产品编码", ExcelImportValidUtil.LENGTH_20, msg);
        } else {
            validStr(data.getPdCode(), "产品编码", ExcelImportValidUtil.LENGTH_50, msg);
        }

        //产品信息
        nonnullValidStr(data.getPdCnName(), "中文名称", ExcelImportValidUtil.LENGTH_50, msg);
        nonnullValidStr(data.getPdCnModel(), "中文型号", ExcelImportValidUtil.LENGTH_50, msg);
        nonnullValidStr(data.getSpecsCnName(), "中文规格", ExcelImportValidUtil.LENGTH_50, msg);

        //生产数量校验
        try {
            BigDecimal count = new BigDecimal(data.getCount());
            if (NumberUtil.isLess(count, new BigDecimal(1))) {
                msg.append("订单数量不在输入范围!");
            }
        } catch (Exception e) {
            msg.append("订单数量输入有误！");
        }
        //成本单价校验
        try {
            BigDecimal unitPrice = new BigDecimal(data.getUnitPrice());
        } catch (Exception e) {
            msg.append("成本单价输入有误！");
        }
        //成本金额校验
        try {
            BigDecimal orderAmount = new BigDecimal(data.getOrderAmount());
        } catch (Exception e) {
            msg.append("成本金额输入有误！");
        }

        if (CharSequenceUtil.isNotBlank(data.getOverShortRatioStr())) {
            try {
                Integer overShortRatio = Integer.valueOf(data.getOverShortRatioStr());
                data.setOverShortRatio(overShortRatio);
            } catch (Exception e) {
                msg.append("溢短比例输入有误！");
            }
        }

        if (CharSequenceUtil.isNotBlank(data.getAvailableStockStr())) {
            try {
                BigDecimal availableStock = new BigDecimal(data.getAvailableStockStr());
                data.setAvailableStock(availableStock);
            } catch (Exception e) {
                msg.append("可用库存输入有误！");
            }
        }

        validStr(data.getRemark(), "备注", ExcelImportValidUtil.LENGTH_100, msg);
        if (msg.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.importFail(msg.toString());
    }


    /**
     * 字符串类型的非空参数的长度校验
     *
     * @param value      待校验的参数
     * @param colName    带校验的参数名
     * @param length     限制长度
     * @param strBuilder 异常信息记录str
     * @return 校验结果
     */
    private boolean nonnullValidStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> result1 = validEmpty(value, colName);
        if (!result1.isSuccess()) {
            strBuilder.append(result1.getMsg());
            return result1.isSuccess();
        }
        BaseResult<Object> result2 = validLength(value, colName, length);
        if (!result2.isSuccess()) {
            strBuilder.append(result2.getMsg());
        }
        return result1.isSuccess() && result2.isSuccess();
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
