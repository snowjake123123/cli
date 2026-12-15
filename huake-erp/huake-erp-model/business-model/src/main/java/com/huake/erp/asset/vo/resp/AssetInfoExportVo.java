package com.huake.erp.asset.vo.resp;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 资产档案导出行：列名与顺序严格等于导入模板 assetInfoImportExcel.xlsx 的 A→AG 共 33 列
 * （表头文案同 {@link com.huake.erp.asset.vo.req.AssetInfoImportData}，含必填列的星号），导出文件可直接改完再导入。
 * <p>
 * 不出 id 类列；权属/状态/来源/保养周期只出名称，日期按 yyyy-MM-dd，与导入侧的解析口径一致。
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoExportVo", description = "资产档案导出行")
public class AssetInfoExportVo implements Serializable {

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
    @DateTimeFormat("yyyy-MM-dd")
    private Date receiveDate;

    @ExcelProperty(value = "存放地点", index = 16)
    private String location;

    @ExcelProperty(value = "预计归还日期", index = 17)
    @DateTimeFormat("yyyy-MM-dd")
    private Date expectReturnDate;

    @ExcelProperty(value = "使用年限（年）", index = 18)
    private Integer useYears;

    @ExcelProperty(value = "入库日期", index = 19)
    @DateTimeFormat("yyyy-MM-dd")
    private Date entryDate;

    @ExcelProperty(value = "预计闲置时间", index = 20)
    @DateTimeFormat("yyyy-MM-dd")
    private Date expectIdleDate;

    @ExcelProperty(value = "闲置原因", index = 21)
    private String idleReason;

    @ExcelProperty(value = "保养周期", index = 22)
    private String maintainCycleName;

    /**
     * 库里存 MM-dd，原样输出，导入侧按「月-日」解析
     */
    @ExcelProperty(value = "年检/年审提醒日", index = 23)
    private String annualCheckDate;

    @ExcelProperty(value = "供应商", index = 24)
    private String supplierName;

    @ExcelProperty(value = "采购单价", index = 25)
    private BigDecimal purchasePrice;

    @ExcelProperty(value = "SN序列号", index = 26)
    private String sn;

    @ExcelProperty(value = "出厂日期", index = 27)
    @DateTimeFormat("yyyy-MM-dd")
    private Date factoryDate;

    @ExcelProperty(value = "购置日期", index = 28)
    @DateTimeFormat("yyyy-MM-dd")
    private Date purchaseDate;

    @ExcelProperty(value = "原值", index = 29)
    private BigDecimal originalValue;

    @ExcelProperty(value = "折旧", index = 30)
    private BigDecimal depreciation;

    /**
     * 净值按导出/导入数据展示和保存，导入校验仍要求与原值、折旧相符
     */
    @ExcelProperty(value = "净值", index = 31)
    private BigDecimal netValue;

    @ExcelProperty(value = "残值", index = 32)
    private BigDecimal residualValue;
}