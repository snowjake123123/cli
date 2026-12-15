package com.huake.erp.business.convert;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;
import com.huake.erp.business.enums.BizSupplyTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.util.Objects;

/**
 * 供货类型枚举转换
 *
 * @author xiaokang
 * @since 2025-03-31
 */
public class BizSupplyTypeConverter implements Converter<Integer> {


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
        BizSupplyTypeEnum enumByValue = BizSupplyTypeEnum.getEnumByValue(value);
        if (Objects.nonNull(enumByValue)) {
            return new WriteCellData<>(enumByValue.getDesc());
        }
        // 入库单、其他入库单、调拨入库单 统称为 库存
        if (BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue().equals(value)
                || BizSourceBillTypeEnum.ENTRY_SHEET.getValue().equals(value)
                || BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue().equals(value)) {
            return new WriteCellData<>(BizSupplyTypeEnum.INVENTORY_ORDER.getDesc());
        }
        return new WriteCellData<>("");
    }

}
