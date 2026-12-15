package com.huake.erp.business.convert;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;
import com.huake.erp.business.enums.BizDeclareCustomsEnum;

import java.util.Objects;

/**
 * 是否报关枚举转换
 *
 * @author xiaokang
 * @since 2025-03-31
 */
public class BizDeclareCustomsConverter implements Converter<Integer> {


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
    public WriteCellData<?> convertToExcelData(Integer value, ExcelContentProperty excelContentProperty,
                                               GlobalConfiguration globalConfiguration) {
        // 判断实体类中获取的值，转换为Excel预期的值，并封装为WriteCellData对象
        BizDeclareCustomsEnum enumByValue = BizDeclareCustomsEnum.getEnumByValue(value);
        if (Objects.nonNull(enumByValue)) {
            return new WriteCellData<>(enumByValue.getDesc());
        }
        return new WriteCellData<>("");
    }

}
