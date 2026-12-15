package com.huake.erp.business.util;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.vo.req.BizProductionBaseImportVo;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

/**
 * @author jiangzc
 * @since 2023-08-10
 */
@Component
public class BizProductionBaseImportValidUtil extends ExcelImportValidUtil<BizProductionBaseImportVo> {


    @Override
    public BaseResult<Object> valid(BizProductionBaseImportVo data) {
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

        //单据日期
        validOrderTime(data, msg);
        //源单类型
        validSourceOrderInfos(data, msg);
        //预计交货日期
        validEstimatedDeliveryDate(data, msg);
        //订单备注
        validStr(data.getOrderCode(), "订单备注", ExcelImportValidUtil.LENGTH_100, msg);

        return BaseResult.ofSuccess();
    }

    private void validEstimatedDeliveryDate(BizProductionBaseImportVo data, StringBuilder msg) {
        if (CharSequenceUtil.isBlank(data.getEstimatedDeliveryDate())) {
            msg.append("预计交货日期不能为空！");
            return;
        }
        try {
            DateTime dateTime = DateUtil.parseDate(data.getEstimatedDeliveryDate());
            data.setDeliveryDate(dateTime);
        } catch (Exception e) {
            msg.append("预计交货日期格式异常，请使用yyyy/MM/dd格式");
        }
    }

    /**
     * 源单信息非空校验校验
     *
     * @param data
     * @param msg
     */
    private void validSourceOrderInfos(BizProductionBaseImportVo data, StringBuilder msg) {
        if (CharSequenceUtil.isBlank(data.getSourceOrderTypeName())) {
            msg.append("源单类型不能为空！");
            return;
        }
        if (CharSequenceUtil.isBlank(data.getSourceOrderCode())) {
            msg.append("源单单号不能为空！");
        }
    }

    private void validOrderTime(BizProductionBaseImportVo data, StringBuilder msg) {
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
