package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单自动/人工选择的销售订单关系。
 *
 * <p>该表保存 AUTO/MANUAL 销售订单关系、客户和制单人快照，以及尚未关联销售订单的 XML 合同协议号。
 * 单据级下游关联仍保存于 fms_tax_refund_customs_related_document。</p>
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_sales_order_rel")
public class FmsTaxRefundCustomsSalesOrderRel extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("电子报关单主表ID")
    private Long customsDeclarationId;

    @ApiModelProperty("销售订单ID，合同未匹配时为空")
    private Long salesOrderId;

    @ApiModelProperty("销售订单号快照，合同未匹配时为空")
    private String salesOrderNo;

    @ApiModelProperty("展示顺序")
    private Integer sortNo;

    @ApiModelProperty("原始 XML 合同协议号")
    private String sourceContractNo;

    @ApiModelProperty("客户ID快照")
    private Long customerId;

    @ApiModelProperty("客户名称快照")
    private String customerName;

    @ApiModelProperty("销售制单人ID快照")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人名称快照")
    private String salesPreparedName;

    @ApiModelProperty("绑定来源：AUTO自动、MANUAL人工选择")
    private String sourceType;
}
