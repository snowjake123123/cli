package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 库存盘点单产品盘点详情信息表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ApiModel("库存盘点单产品盘点详情信息表")
@TableName("wms_inventory_check_pd_details")
public class WmsInventoryCheckPdDetails implements Serializable {
    @Serial
    private static final long serialVersionUID = -3038555269886253274L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id,保存操作前端忽略")
    private Long id;

    @TableField("check_product_id")
    @ApiModelProperty("产品信息主键id")
    private Long checkProductId;

    @TableField("position_id")
    @ApiModelProperty("仓位id")
    private Long positionId;

    @TableField("position_code")
    @ApiModelProperty("仓位编码")
    private String positionCode;

    @TableField("warehouse_id")
    @ApiModelProperty("盘点仓库id")
    private Long warehouseId;

    @TableField("system_batch_no")
    @ApiModelProperty("系统批次号快照；未启用批次时为空字符串")
    private String systemBatchNo;

    @TableField("external_batch_no")
    @ApiModelProperty("外部批次号快照；未提供时为空字符串")
    private String externalBatchNo;

    @TableField("external_batch_key")
    @ApiModelProperty("外部批次规范化唯一键")
    private String externalBatchKey;

    @TableField("production_date")
    @ApiModelProperty("生产日期快照")
    private LocalDate productionDate;

    @TableField("expiry_date")
    @ApiModelProperty("失效日期快照")
    private LocalDate expiryDate;

    @TableField("batch_source")
    @ApiModelProperty("批次来源展示快照，取WMS系统批次来源名称，只读")
    private String batchSource;

    @TableField("batch_source_type")
    @ApiModelProperty("批次来源类型快照，取WMS系统批次来源类型编码，只读")
    private Integer batchSourceType;

    @TableField("book_amount")
    @ApiModelProperty("账面数量")
    private BigDecimal bookAmount;

    @NotNull
    @TableField("check_amount")
    @ApiModelProperty("盘点数量")
    private BigDecimal checkAmount;

    @TableField("profit_amount")
    @ApiModelProperty("盘盈数量")
    private BigDecimal profitAmount;

    @TableField("shortages_amount")
    @ApiModelProperty("盘亏数量")
    private BigDecimal shortagesAmount;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

    @TableField("checker_id")
    @ApiModelProperty("盘点人id")
    private Long checkerId;

    @TableField("checker_name")
    @ApiModelProperty("盘点人姓名")
    private String checkerName;

    @TableField("check_time")
    @ApiModelProperty("盘点时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date checkTime;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
