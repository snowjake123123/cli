package com.huake.erp.business.util;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.vo.req.BizDomesticBaseImportVo;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

/**
 * @author jiangzc
 * @since 2023-10-11
 */
@Component
public class BizDomesticBaseImportValidUtil extends ExcelImportValidUtil<BizDomesticBaseImportVo> {


    @Override
    public BaseResult<Object> valid(BizDomesticBaseImportVo data) {
        StringBuilder msg = new StringBuilder();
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

        //单据日期/订单有效期/交货日期
        validOrderTime(data, msg);
        //销售类型
        validSaleType(data, msg);

        validStr(data.getCustomerOrderNumber(), "客户订单号", ExcelImportValidUtil.LENGTH_20, msg);

        if (CharSequenceUtil.isBlank(data.getCustomerCode())) {
            msg.append("客户编码不能为空!");
        }
        //收款条件
        validCollectionTerm(data, msg);
        //订单备注
        validStr(data.getReplenishClauseContent(), "补充条款", ExcelImportValidUtil.LENGTH_100, msg);
        validStr(data.getFrontMarkDescription(), "正唛描述", ExcelImportValidUtil.LENGTH_100, msg);
        validStr(data.getSideMarkDescription(), "侧唛描述", ExcelImportValidUtil.LENGTH_100, msg);
        validStr(data.getRemark(), "订单备注", ExcelImportValidUtil.LENGTH_100, msg);
        if (msg.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.importFail(msg.toString());
    }

    private void validCollectionTerm(BizDomesticBaseImportVo data, StringBuilder msg) {
        if (CharSequenceUtil.containsBlank(data.getCollectionTermStr()) && Validator.isChinese(data.getCollectionTermStr())) {
            String collectionTermStr = CharSequenceUtil.cleanBlank(data.getCollectionTermStr());
            if (CharSequenceUtil.isBlank(collectionTermStr)) {
                msg.append("收款条件不能为空");
            }
        }
    }


    private void validSaleType(BizDomesticBaseImportVo data, StringBuilder msg) {
        if (CharSequenceUtil.isBlank(data.getSaleTypeStr())) {
            msg.append("销售类型不能为空；");
        }
    }

    private void validOrderTime(BizDomesticBaseImportVo data, StringBuilder msg) {
        if (CharSequenceUtil.isBlank(data.getOrderTimeStr())) {
            msg.append("单据日期不能为空！");
            return;
        }
        try {
            DateTime dateTime = DateUtil.parseDate(data.getOrderTimeStr());
            data.setOrderTime(dateTime);
        } catch (Exception e) {
            msg.append("单据日期格式异常，请使用yyyy/MM/dd格式");
        }
        if (CharSequenceUtil.isBlank(data.getValidityPeriodStr())) {
            msg.append("订单有效期不能为空！");
            return;
        }
        try {
            DateTime dateTime = DateUtil.parseDate(data.getValidityPeriodStr());
            data.setValidityPeriod(dateTime);
        } catch (Exception e) {
            msg.append("订单有效期格式异常，请使用yyyy/MM/dd格式");
        }
        if (CharSequenceUtil.isBlank(data.getDeliveryDateStr())) {
            msg.append("交货日期不能为空！");
            return;
        }
        try {
            DateTime dateTime = DateUtil.parseDate(data.getDeliveryDateStr());
            data.setDeliveryDate(dateTime);
        } catch (Exception e) {
            msg.append("交货日期格式异常，请使用yyyy/MM/dd格式");
        }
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
