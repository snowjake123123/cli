package com.huake.erp.wms.vo.resp.inv;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.convert.DateConverter;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-10-08
 */
@Data
public class WmsInvRecordVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2926017029466536758L;

    @ApiModelProperty(value = "产品ID")
    @ExcelIgnore
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @ExcelProperty(value = "产品编码", index = 1)
    private String pdCode;

    @ExcelIgnore
    @ApiModelProperty(value = "产品SKUID")
    private Long skuPdId;

    @ExcelProperty(value = "SKU编码", index = 2)
    @ApiModelProperty(value = "产品SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "中文名称")
    @ExcelProperty(value = "产品名称", index = 3)
    private String pdCnName;
    /**
     * 产品型号中文
     */
    @ApiModelProperty("产品型号中文")
    @ExcelProperty(value = "中文型号", index = 4)
    private String pdCnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    @ExcelProperty(value = "英文型号", index = 5)
    private String pdEnModel;

    @ApiModelProperty(value = "产品中文规格")
    @ExcelProperty(value = "中文规格", index = 6)
    private String specsCnName;

    @ApiModelProperty(value = "仓库ID")
    @ExcelIgnore
    private Long warehouseId;

    @ApiModelProperty(value = "仓库名称")
    @ExcelProperty(value = "仓库名称", index = 0)
    private String warehouseName;

    @ApiModelProperty(value = "仓位ID")
    @ExcelIgnore
    private Long positionId;

    @ApiModelProperty(value = "仓位编码")
    @ExcelIgnore
    private String positionCode;

    @ApiModelProperty(value = "操作类型")
    @ExcelIgnore
    private Integer operateType;

    @ApiModelProperty(value = "操作类型名称")
    @ExcelProperty(value = "操作类型", index = 7)
    private String operateTypeName;

    @ApiModelProperty(value = "操作数量")
    @ExcelProperty(value = "操作数量", index = 8)
    private BigDecimal operateCount;

    @ApiModelProperty(value = "剩余可用库存")
//    @ExcelProperty(value = "剩余可用库存", index = 9)
    @ExcelIgnore
    private BigDecimal remnantAvlCount;

    @ExcelProperty(value = "库存数量", index = 9)
    @ApiModelProperty(value = "库存数量-导出用此字段")
    private BigDecimal remnantInvCount;

    @ApiModelProperty(value = "库存数量-列表用此字段")
    @ExcelIgnore
    private BigDecimal currentInvCount;

    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ExcelProperty(value = "操作时间", index = 10, converter = DateConverter.class)
    private Date operateTime;

    @ApiModelProperty(value = "源单单号")
    @ExcelProperty(value = "源单单号", index = 11)
    private String saleOrderCode;
    @ExcelIgnore
    @ApiModelProperty(value = "源单单号集合")
    private List<String> saleOrderCodeList;

    @ApiModelProperty(value = "订单ID")
    @ExcelIgnore
    private Long orderId;

    @ApiModelProperty(value = "订单类型")
    @ExcelIgnore
    private Integer orderType;

    @ApiModelProperty(value = "订单类型名称")
    @ExcelProperty(value = "单据类型", index = 13)
    private String orderTypeName;

    @ApiModelProperty(value = "订单编号")
    @ExcelProperty(value = "单据编号", index = 12)
    private String orderCode;

    @ApiModelProperty(value = "订单制单人ID")
    @ExcelIgnore
    private Long orderCreateBy;

    @ApiModelProperty(value = "订单制单人名称")
    @ExcelProperty(value = "制单人", index = 14)
    private String orderCreateName;

    @ApiModelProperty(value = "备注")
    @ExcelIgnore
    private String remark;

    @ApiModelProperty(value = "库存ID")
    @ExcelIgnore
    private Long invId;

    @ApiModelProperty(value = "记录ID", hidden = true)
    @JsonIgnore
    @ExcelIgnore
    private BigInteger recordId;

    @ApiModelProperty(value = "入库单价")
    @ExcelIgnore
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "记录状态，0正常1锁定中2已作废")
    @TableField("record_status")
    @ExcelIgnore
    private Integer recordStatus;

    @ExcelProperty(value = "记录状态", index = 15)
    private String recordStatusName;
}
