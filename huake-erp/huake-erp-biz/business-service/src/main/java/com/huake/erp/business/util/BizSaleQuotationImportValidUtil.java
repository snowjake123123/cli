package com.huake.erp.business.util;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.business.enums.SaleQuotationTypeEnum;
import com.huake.erp.business.vo.req.BizSaleQuotationData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-26
 */
@Component
public class BizSaleQuotationImportValidUtil extends ExcelImportValidUtil<BizSaleQuotationData> {

    @Resource
    BpDynamicCheckUtil dynamicCheckUtil;

    @Override
    public BaseResult<Object> valid(BizSaleQuotationData data) {
        return validRequired(data);
    }

    /**
     * 导入校验规则
     *
     * @param data 导入数据
     * @return 是否成功
     */
    private BaseResult<Object> validRequired(BizSaleQuotationData data) {
        if (ObjectUtil.isNull(data)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_DATA_ABNORMAL);
        }
        StringBuilder msg = new StringBuilder();
        // 必填校验
        verifyRequired(data, msg);
        // 校验非必填
        verifyOptional(data, msg);

        return msg.isEmpty() ? BaseResult.ofSuccess() : BaseResult.importFail(msg.toString());
    }

    /**
     * 校验非必填字段
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void verifyOptional(BizSaleQuotationData data, StringBuilder msg) {
        // 联系人
        dynamicCheckUtil.verifyLength(data.getContactName(), "联系人", LENGTH_10, msg);
        // 联系电话
        dynamicCheckUtil.verifyLength(data.getContactNum(), "联系电话", LENGTH_20, msg);
        // 报价单位
        dynamicCheckUtil.verifyLength(data.getQuotationUnit(), "报价单位", LENGTH_20, msg);
        // 报价部门
        dynamicCheckUtil.verifyLength(data.getQuotationDeptName(), "报价部门", LENGTH_20, msg);
        // 报价人
        dynamicCheckUtil.verifyLength(data.getCreateName(), "报价人", LENGTH_20, msg);
        // 结算方式
        dynamicCheckUtil.verifyLength(data.getClearingFormName(), "结算方式", LENGTH_20, msg);
        // 贸易术语
        dynamicCheckUtil.verifyLength(data.getTradTermName(), "贸易术语", LENGTH_20, msg);
        // 运输方式
        dynamicCheckUtil.verifyLength(data.getShippingTypeName(), "运输方式", LENGTH_20, msg);
        // 原产地
        dynamicCheckUtil.verifyLength(data.getSourceArea(), "原产地", LENGTH_100, msg);
        // 装运港口
        dynamicCheckUtil.verifyLength(data.getShippingPortName(), "装运港口", LENGTH_20, msg);
        // 目的港口
        dynamicCheckUtil.verifyLength(data.getUnloadingPortName(), "目的港口", LENGTH_20, msg);
    }

    /**
     * 校验必填字段
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void verifyRequired(BizSaleQuotationData data, StringBuilder msg) {
        // 单据编码
        validStr(data.getSheetCode(), "单据编码", LENGTH_10, msg);
        // 单据日期
        validStr(data.getSheetTime(), "单据日期", LENGTH_10, msg);
        // 报价类型
        validQuotationType(data, msg);
        // 客户名称
        validStr(data.getCustomerCode(), "客户名称", LENGTH_100, msg);
        // 币别
        validStr(data.getCurrencyName(), "币别", LENGTH_10, msg);
        // 交货日期
        validStr(data.getDeliveryDate(), "交货日期", LENGTH_10, msg);
        // 报价有效期
        validStr(data.getQuotationValidity(), "报价有效期", LENGTH_10, msg);
    }


    /**
     * 校验报价类型
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void validQuotationType(BizSaleQuotationData data, StringBuilder msg) {
        boolean result = validStr(data.getQuotationTypeName(), "报价类型", LENGTH_4, msg);
        if (result) {
            if (SaleQuotationTypeEnum.DOMESTIC.getDesc().equals(data.getQuotationTypeName())) {
                data.setQuotationType(SaleQuotationTypeEnum.DOMESTIC.getVal());
            }
            if (SaleQuotationTypeEnum.EXPORT.getDesc().equals(data.getQuotationTypeName())) {
                data.setQuotationType(SaleQuotationTypeEnum.EXPORT.getVal());
            }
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
