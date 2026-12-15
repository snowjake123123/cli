package com.huake.erp.model.base.convert;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;
import com.huake.erp.model.base.enums.EnableDisableEnum;

import java.util.Objects;

/**
 * 启用|禁用 导出转换
 *
 * @author xiaokang
 * @since 2023-03-17
 */
public class EnableDisableConverter implements Converter<Integer> {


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
    public WriteCellData<?> convertToExcelData(Integer enableStatus, ExcelContentProperty excelContentProperty,
                                               GlobalConfiguration globalConfiguration) {
        // 判断实体类中获取的值，转换为Excel预期的值，并封装为WriteCellData对象
        EnableDisableEnum enableDisableEnum = EnableDisableEnum.parseValue(enableStatus);
        if (Objects.nonNull(enableDisableEnum)) {
            return new WriteCellData<>(enableDisableEnum.getDescription());
        }
        return new WriteCellData<>("");
    }

}
