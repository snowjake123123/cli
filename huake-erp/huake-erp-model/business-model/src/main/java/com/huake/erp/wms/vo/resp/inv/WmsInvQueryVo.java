package com.huake.erp.wms.vo.resp.inv;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-09-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "wmsInvQueryVo", description = "库存余额")
public class WmsInvQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1942923742244309914L;

    @ApiModelProperty(value = "虚拟ID，仅在库存余额导出所选时使用")
    @ExcelIgnore
    private String vtId;

    @ApiModelProperty(value = "库存ID")
    @ExcelIgnore
    private Long invId;

    @ApiModelProperty(value = "产品ID")
    @ExcelIgnore
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @ExcelProperty(value = "产品编码", order = 1)
    @ColumnWidth(20)
    private String pdCode;

    @ApiModelProperty("skuPdId")
    @ExcelIgnore
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    @ExcelProperty(value = "SKU编码", order = 2)
    @ColumnWidth(20)
    private String skuPdCode;

    @ApiModelProperty(value = "中文名称")
    @ExcelProperty(value = "中文名称", order = 3)
    @ColumnWidth(20)
    private String pdCnName;

    @ApiModelProperty(value = "中文规格")
    @ExcelProperty(value = "中文规格", order = 5)
    @ColumnWidth(20)
    private String specsCnName;

    @ApiModelProperty(value = "中文型号")
    @ExcelProperty(value = "中文型号", order = 4)
    @ColumnWidth(20)
    private String pdCnModel;

    @ApiModelProperty(value = "仓库ID")
    @ExcelIgnore
    private String whsId;

    @ApiModelProperty(value = "仓库名称")
    @ExcelProperty(value = "仓库名称", order = 11)
    @ColumnWidth(20)
    private String whsName;

    @ApiModelProperty(value = "仓库类型 1-标准 2-赠品 3-次品")
    @ExcelIgnore
    private Integer whsType;

    @ApiModelProperty(value = "仓库类型名称")
    @ExcelProperty(value = "仓库类型", order = 12)
    @ColumnWidth(20)
    private String whsTypeName;

    @ApiModelProperty(value = "仓位ID")
    @ExcelIgnore
    private String posId;

    @ApiModelProperty(value = "仓位编码")
    @ExcelIgnore
    private String posCode;

    @ApiModelProperty(value = "库存数量")
    @ExcelProperty(value = "库存数量", order = 7)
    @ColumnWidth(20)
    private BigDecimal invCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "可用数量")
    @ExcelProperty(value = "可用库存", order = 10)
    @ColumnWidth(20)
    private BigDecimal avlCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "冻结数量")
    @ExcelProperty(value = "冻结库存", order = 8)
    @ColumnWidth(20)
    private BigDecimal frzCount = BigDecimal.ZERO;

    @ApiModelProperty("锁定数量")
    @ExcelProperty(value = "锁定数量", order = 9)
    @ColumnWidth(20)
    private BigDecimal lockCount;

    @ApiModelProperty(value = "计量单位名称")
    @ExcelProperty(value = "计量单位名称", order = 6)
    @ColumnWidth(20)
    private String meterUnitName;

    @ExcelIgnore
    @ApiModelProperty(value = "导入时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ExcelIgnore
    @ApiModelProperty(value = "导入人名称")
    private String createByName;

//    public void setVtId() {
//        this.vtId = CharSequenceUtil.format("{}，{}", this.getSkuPdId(), this.getWhsId());
//    }

    public String getVtId() {
        return CharSequenceUtil.format("{}，{}", this.getSkuPdId(), this.getWhsId());
    }
}
