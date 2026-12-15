package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.wms.vo.resp.WmsProductCommonBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 生产退货-产品信息
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizProductionReturnProductListVo", description = "生产退货-产品信息")
public class BizProductionReturnProductListVo extends WmsProductCommonBase {

    @Serial
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "单据类型 43-生产退货单")
    private Integer billType;

    @ApiModelProperty(value = "产品对应的生产任务单ID")
    private Long productionId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "入库数量")
    private BigDecimal entryCount;

    @ApiModelProperty(value = "生产数量")
    private BigDecimal productionCount;

    @ApiModelProperty(value = "已退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnedCount;

    @ApiModelProperty(value = "退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnsCount;

    @ApiModelProperty(value = "退货原因 - 基础资料ID")
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因")
    private String returnReason;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "单价")
    @TableField(exist = false)
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "金额")
    @TableField(exist = false)
    private BigDecimal amount;

    @ApiModelProperty(value = "生产周期（天）")
    @TableField(exist = false)
    private Integer cycle;

    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty("SKU快照ID")
    private Long skuSnapshotId;
}

