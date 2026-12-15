package com.huake.erp.product.util;

import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.vo.req.PdImportVo;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-08-10
 */
@Component
public class PdImportValidUtil extends ExcelImportValidUtil<PdImportVo> {

    @Override
    public BaseResult<Object> valid(PdImportVo data) {
        StringBuilder msg = new StringBuilder();
        //编码规则长度校验
        if (CharSequenceUtil.isNotBlank(data.getPdCode())) {
            String pdCode = data.getPdCode();
            //判断编码规则是否包含中文，若包含，则长度限制为20
            if (Validator.hasChinese(pdCode)) {
                validStr(data.getPdCode(), "产品编码", ExcelImportValidUtil.LENGTH_20, msg);
            } else {
                validStr(data.getPdCode(), "产品编码", ExcelImportValidUtil.LENGTH_50, msg);
            }
        }

        //产品名称
        nonnullValidStr(data.getPdCnName(), "中文名称", ExcelImportValidUtil.LENGTH_50, msg);
        nonnullValidStr(data.getPdEnName(), "英文名称", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getPdCnModel(), "中文型号", ExcelImportValidUtil.LENGTH_200, msg);
        validStr(data.getPdEnModel(), "英文型号", ExcelImportValidUtil.LENGTH_200, msg);
        nonnullValidStr(data.getSpecsCnName(), "中文规格", ExcelImportValidUtil.LENGTH_3000, msg);
        nonnullValidStr(data.getSpecsEnName(), "英文规格", ExcelImportValidUtil.LENGTH_3000, msg);

        //产品分类校验
        nonnullValidStr(data.getCategoryName(), "产品分类", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getCustomsCnName(), "海关中文名", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getCustomsEnName(), "海关英文名", ExcelImportValidUtil.LENGTH_50, msg);
        //基础资料-税率值/退税率校验
        validTax(data, msg);
        //原产国家校验
        validCountries(data);
        validStr(data.getPlaceOrigin(), "产品产地", ExcelImportValidUtil.LENGTH_50, msg);
        //计量单位校验
        validMeterUnitCleanBlank(data);
        //产品状态校验
        pdTypeNameCleanBlank(data);
        //产品备注
        validStr(data.getProductRemark(), "产品备注", ExcelImportValidUtil.LENGTH_100, msg);
        //供货商编码校验
        validSupplier(data, msg);
        //供应商备注
        validStr(data.getSupplierRemark(), "厂家货号", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getSupplierRemark(), "生产周期", ExcelImportValidUtil.LENGTH_50, msg);
        validStr(data.getSupplierRemark(), "供应商备注", ExcelImportValidUtil.LENGTH_100, msg);

        if (msg.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.importFail(msg.toString());
    }


    /**
     * 产品状态去除空格
     *
     * @param data
     */
    private void pdTypeNameCleanBlank(PdImportVo data) {
        if (CharSequenceUtil.isNotBlank(data.getPdTypeName())) {
            String pdTypeName = data.getPdTypeName();
            if (CharSequenceUtil.containsBlank(pdTypeName) && Validator.isChinese(pdTypeName)) {
                pdTypeName = CharSequenceUtil.cleanBlank(data.getPdTypeName());
                data.setPdTypeName(pdTypeName);
            }
        }
    }


    /**
     * 计量单位校验
     *
     * @param data
     */
    private void validMeterUnitCleanBlank(PdImportVo data) {
        if (CharSequenceUtil.isNotBlank(data.getMeterUnitName())) {
            String meterUnitName = data.getMeterUnitName();
            if (CharSequenceUtil.containsBlank(meterUnitName) && Validator.isChinese(meterUnitName)) {
                meterUnitName = CharSequenceUtil.cleanBlank(data.getMeterUnitName());
            }
            if (!Validator.hasChinese(meterUnitName)) {
                meterUnitName = data.getMeterUnitName().toLowerCase();
            }
            data.setMeterUnitName(meterUnitName);
        }

    }

    private void validSupplier(PdImportVo data, StringBuilder msg) {
        BaseResult<Object> result1 = validEmpty(data.getSupplierCode(), "供货商编码");
        if (!result1.isSuccess()) {
            msg.append(result1.getMsg());
        }
    }


    private void validCountries(PdImportVo data) {
        if (CharSequenceUtil.isNotBlank(data.getCountryName())) {
            String cleanedStr = data.getCountryName();
            //如果输入名称未全汉字，并且包含空格，清除空格
            if (CharSequenceUtil.containsBlank(cleanedStr) && Validator.isChinese(cleanedStr)) {
                cleanedStr = CharSequenceUtil.cleanBlank(data.getCountryName());
                data.setCountryName(cleanedStr);
            }
        }

    }

    /**
     * 税额相关校验
     *
     * @param data
     * @param msg
     */
    private void validTax(PdImportVo data, StringBuilder msg) {
        if (ObjectUtil.isNotNull(data.getValueAddedTax())) {
            try {
                String s = CharSequenceUtil.removeAll(data.getValueAddedTax(), "%");
                BigDecimal bigDecimal = new BigDecimal(s);
                data.setValueAddedTaxValue(bigDecimal);
            } catch (Exception e) {
                msg.append("; 增值税输入有误");
            }
        }
        if (ObjectUtil.isNotNull(data.getTaxRefundRate())) {
            try {
                String s = CharSequenceUtil.removeAll(data.getTaxRefundRate(), "%");
                BigDecimal bigDecimal = new BigDecimal(s);
                data.setTaxRefundRateValue(bigDecimal);
            } catch (Exception e) {
                msg.append("; 退税率输入有误");
            }
        }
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
