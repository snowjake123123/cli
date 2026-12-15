package com.huake.erp.business.vo.req.file;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.NumberFormat;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出口订单产品导入信息
 *
 * @author heyangyang
 * @since 2023-10-06
 */
@Getter
@Setter
public class BizExportOrderProductImportVo implements Serializable {

    /**
     * 单据编号
     */
    @ExcelProperty(index = 0)
    @Size(max = 64, message = "{Size.BizExportOrderProductImportVo.code}")
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.code}")
    private String code;

    /**
     * 产品编码
     */
    @ExcelProperty(index = 1)
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.pdCode}")
    private String pdCode;

    /**
     * 产品中文名称
     */
    @ExcelProperty(index = 2)
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.pdCnName}")
    private String pdCnName;

    /**
     * 产品中文型号
     */
    @ExcelProperty(index = 3)
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.pdCnModel}")
    private String pdCnModel;

    /**
     * 中文规格
     */
    @ExcelProperty(index = 4)
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.specsCnName}")
    private String specsCnName;

    /**
     * 单价
     */
    @ExcelProperty(index = 5)
    @NotNull(message = "{NotNull.BizExportOrderProductImportVo.unitPrice}")
    @NumberFormat("0.00")
    private BigDecimal unitPrice;

    /**
     * 订单数量
     */
    @ExcelProperty(index = 6)
    @NotNull(message = "{NotNull.BizExportOrderProductImportVo.quantity}")
    private BigDecimal quantity;

    /**
     * 计量单位
     */
    @ExcelProperty(index = 7)
    @NotBlank(message = "{NotBlank.BizExportOrderProductImportVo.meterUnitName}")
    private String meterUnitName;

    /**
     * 金额
     */
    @ExcelProperty(index = 8)
    @NotNull(message = "{NotNull.BizExportOrderProductImportVo.orderAmount}")
    @NumberFormat("0.00")
    private BigDecimal orderAmount;

    /**
     * 溢短比例
     */
    @ExcelProperty(index = 9)
    private Integer overshortRatio;

    /**
     * 备货方式(需要转换数据 0-库存 1-采购 2-生产)
     */
    @ExcelProperty(index = 10)
    private String stockUpName;

    /**
     * 赠品数量
     */
    @ExcelProperty(index = 11)
    private BigDecimal giveawayCount;

    /**
     * 备注
     */
    @ExcelProperty(index = 12)
    private String remark;

}
