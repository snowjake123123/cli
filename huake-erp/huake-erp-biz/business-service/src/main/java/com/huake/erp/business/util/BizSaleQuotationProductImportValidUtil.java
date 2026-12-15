package com.huake.erp.business.util;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.vo.req.BizSaleQuotationProductData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

/**
 * 销售报价单导入数据校验工具类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-12
 */
@Component
public class BizSaleQuotationProductImportValidUtil extends ExcelImportValidUtil<BizSaleQuotationProductData> {
    @Override
    public BaseResult<Object> valid(BizSaleQuotationProductData data) {
        return validRequired(data);
    }


    private BaseResult<Object> validRequired(BizSaleQuotationProductData data) {
        if (ObjectUtil.isNull(data)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_DATA_ABNORMAL);
        }
        StringBuilder msg = new StringBuilder();
        // 单据编码
        validStr(data.getSheetCode(), "单据编码", LENGTH_20, msg);
        // 产品编码
        validStr(data.getPdCode(), "产品编码", LENGTH_20, msg);
        // 中文名称
        validStr(data.getPdCnName(), "中文名称", LENGTH_50, msg);
        // 中文型号
        validStr(data.getPdCnModel(), "中文型号", LENGTH_100, msg);
        // 中文规格
        validStr(data.getSpecsCnName(), "中文规格", LENGTH_100, msg);
        // 单价
        validStr(data.getUnitPrice(), "金额", LENGTH_20, msg);
        // 订单数量
        validStr(data.getPdNum(), "订单数量", LENGTH_20, msg);
        // 计量单位
        validStr(data.getMeterUnitName(), "计量单位", LENGTH_32, msg);
        // 金额
        validStr(data.getOrderPrice(), "金额", LENGTH_20, msg);
        // 赠品数量
        validField(validLength(data.getGiveawayCount(), "赠品数量", LENGTH_20), msg);
        // 备注
        validStr(data.getRemark(), "备注", LENGTH_100, msg);

        return msg.isEmpty() ? BaseResult.ofSuccess() : BaseResult.importFail(msg.toString());
    }

    private void validField(BaseResult<Object> data, StringBuilder msg) {
        if (!data.isSuccess()) {
            msg.append(data.getMsg());
        }
    }

    /**
     * 校验Str参数
     *
     * @param value      参数值
     * @param colName    列名
     * @param length     长度
     * @param strBuilder 信息
     * @return 信息
     */
    public boolean validStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> r1 = validEmpty(value, colName);
        BaseResult<Object> r2 = validLength(value, colName, length);
        if (!r1.isSuccess()) {
            strBuilder.append(r1.getMsg());
        }
        if (!r2.isSuccess()) {
            strBuilder.append(r2.getMsg());
        }
        return r1.isSuccess() && r2.isSuccess();
    }
}
