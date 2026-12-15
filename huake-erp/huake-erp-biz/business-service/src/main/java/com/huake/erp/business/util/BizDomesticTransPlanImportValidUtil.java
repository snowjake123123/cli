package com.huake.erp.business.util;

import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.vo.req.BizDomesticTransPlanImportVo;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

/**
 * @author jiangzc
 * @since 2023-10-11
 */
@Component
public class BizDomesticTransPlanImportValidUtil extends ExcelImportValidUtil<BizDomesticTransPlanImportVo> {


    @Override
    public BaseResult<Object> valid(BizDomesticTransPlanImportVo data) {
        StringBuilder msg = new StringBuilder();
        //非空校验
        if (CharSequenceUtil.isBlank(data.getOrderCode())) {
            msg.append("单据编号不能为空!");
            return BaseResult.ofFail(CommonErrorCode.DOCUMENT_NUMBER_CANNOT_BE_EMPTY);
        }
        //方案名称
        if (CharSequenceUtil.isNotBlank(data.getTransportationMode())) {
            String transportationMode = data.getTransportationMode();
            if (CharSequenceUtil.containsBlank(transportationMode) && Validator.isChinese(transportationMode)) {
                transportationMode = CharSequenceUtil.cleanBlank(data.getTransportationMode());
                data.setTransportationMode(transportationMode);
            }
            if (ObjectUtil.notEqual(data.getTransportationMode(), "物流收货地址")
                    || ObjectUtil.notEqual(data.getTransportationMode(), "客户收货地址")) {
                msg.append("方案名称异常！");
            }
        }
        validStr(data.getRecipient(), "收件单位", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getTransportName(), "运输方式", ExcelImportValidUtil.LENGTH_20, msg);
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
