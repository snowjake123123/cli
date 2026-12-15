package com.huake.erp.asset.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 资产档案导入行（对应 assetInfoImportExcel.xlsx 的 A→AH 共 34 列，顺序固定）
 * <p>
 * 全部列按字符串接收：日期/数字在 Service 里自解析，才能把「格式无法识别」落到具体行上，
 * 而不是让 EasyExcel 的类型转换异常打断整个导入。
 * <p>
 * {@code @ExcelProperty} 的表头文案写模板单元格 trim 后的形式：EasyExcel 3.3.1 默认 autoTrim，
 * 「规格型号 」「入库日期 」「供应商 」这类带尾随空格的单元格读出来已不带空格，
 * 而 ExcelMergeListener 是精确等值比较，注解里多写一个空格就永远校验不过。
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
public class AssetInfoImportData extends RowIndex {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "资产编号", index = 0)
    private String billCode;

    @ExcelProperty(value = "资产名称 *", index = 1)
    private String assetName;

    @ExcelProperty(value = "规格型号", index = 2)
    private String specModel;

    @ExcelProperty(value = "资产分类", index = 3)
    private String categoryName;

    @ExcelProperty(value = "计量单位", index = 4)
    private String meterUnitName;

    @ExcelProperty(value = "品牌", index = 5)
    private String brand;

    @ExcelProperty(value = "制造厂商", index = 6)
    private String manufacturer;

    @ExcelProperty(value = "资产来源", index = 7)
    private String sourceTypeName;

    @ExcelProperty(value = "资产状态 *", index = 8)
    private String assetStatusName;

    @ExcelProperty(value = "资产权属", index = 9)
    private String ownershipName;

    @ExcelProperty(value = "归属部门", index = 10)
    private String ownDeptName;

    @ExcelProperty(value = "使用人", index = 11)
    private String useUserName;

    @ExcelProperty(value = "使用部门", index = 12)
    private String useDeptName;

    @ExcelProperty(value = "领用人", index = 13)
    private String receiveUserName;

    @ExcelProperty(value = "领用部门", index = 14)
    private String receiveDeptName;

    @ExcelProperty(value = "领用日期", index = 15)
    private String receiveDateText;

    @ExcelProperty(value = "存放地点", index = 16)
    private String location;

    @ExcelProperty(value = "预计归还日期", index = 17)
    private String expectReturnDateText;

    @ExcelProperty(value = "使用年限（年）", index = 18)
    private String useYearsText;

    @ExcelProperty(value = "入库日期", index = 19)
    private String entryDateText;

    @ExcelProperty(value = "预计闲置时间", index = 20)
    private String expectIdleDateText;

    @ExcelProperty(value = "闲置原因", index = 21)
    private String idleReason;

    @ExcelProperty(value = "保养周期", index = 22)
    private String maintainCycleName;

    @ExcelProperty(value = "年检/年审提醒日", index = 23)
    private String annualCheckDateText;

    @ExcelProperty(value = "供应商", index = 24)
    private String supplierName;

    @ExcelProperty(value = "采购单价", index = 25)
    private String purchasePriceText;

    @ExcelProperty(value = "SN序列号", index = 26)
    private String sn;

    @ExcelProperty(value = "出厂日期", index = 27)
    private String factoryDateText;

    @ExcelProperty(value = "购置日期", index = 28)
    private String purchaseDateText;

    @ExcelProperty(value = "原值", index = 29)
    private String originalValueText;

    @ExcelProperty(value = "折旧", index = 30)
    private String depreciationText;

    /**
     * 净值列用于校验并落库
     */
    @ExcelProperty(value = "净值", index = 31)
    private String netValueText;

    @ExcelProperty(value = "残值", index = 32)
    private String residualValueText;

    /**
     * 选填的资产备注，最多 100 个字符
     */
    @ExcelProperty(value = "备注", index = 33)
    private String remark;

    @ExcelIgnore
    private Long assetId;

    @ExcelIgnore
    private Long standardItemId;

    @ExcelIgnore
    private String specName;

    @ExcelIgnore
    private Long categoryId;

    @ExcelIgnore
    private Integer ownership;

    @ExcelIgnore
    private Integer sourceType;

    @ExcelIgnore
    private Integer assetStatus;

    @ExcelIgnore
    private Integer maintainCycle;

    @ExcelIgnore
    private Long useUserId;

    @ExcelIgnore
    private Long useDeptId;

    @ExcelIgnore
    private Long ownDeptId;

    @ExcelIgnore
    private Long receiveUserId;

    @ExcelIgnore
    private Long receiveDeptId;

    @ExcelIgnore
    private Long supplierId;

    @ExcelIgnore
    private Date receiveDate;

    @ExcelIgnore
    private Date expectReturnDate;

    @ExcelIgnore
    private Date entryDate;

    @ExcelIgnore
    private Date expectIdleDate;

    @ExcelIgnore
    private Integer useYears;

    @ExcelIgnore
    private String annualCheckDate;

    @ExcelIgnore
    private BigDecimal purchasePrice;

    @ExcelIgnore
    private Date factoryDate;

    @ExcelIgnore
    private Date purchaseDate;

    @ExcelIgnore
    private BigDecimal originalValue;

    @ExcelIgnore
    private BigDecimal netValue;

    @ExcelIgnore
    private BigDecimal depreciation;

    @ExcelIgnore
    private BigDecimal residualValue;
}
