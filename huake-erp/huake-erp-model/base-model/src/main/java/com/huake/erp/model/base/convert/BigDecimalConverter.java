package com.huake.erp.model.base.convert;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * 供货类型枚举转换 慎用 仅适用于2位小数
 *
 * @author xiaokang
 * @since 2025-03-31
 */
public class BigDecimalConverter implements Converter<BigDecimal> {


    @Override
    public Class<?> supportJavaTypeKey() {
        // 实体类中对象属性类型
        return Integer.class;
    }

    @Override
    public CellDataTypeEnum supportExcelTypeKey() {
        // Excel中对应的CellData属性类型
        return CellDataTypeEnum.STRING;
    }


    @Override
    public WriteCellData<?> convertToExcelData(BigDecimal value, ExcelContentProperty excelContentProperty, GlobalConfiguration globalConfiguration) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        // 定义格式并强制四舍五入
        DecimalFormat df = new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.US));
        // df.setRoundingMode(RoundingMode.HALF_UP);
        return new WriteCellData<>(df.format(value));
    }

    public static void main(String[] args) {
        String a = "798.765000";
        DecimalFormat df = new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.US));
        // df.setRoundingMode(RoundingMode.HALF_UP);
        System.out.println(df.format(new BigDecimal(a)));
    }

}
