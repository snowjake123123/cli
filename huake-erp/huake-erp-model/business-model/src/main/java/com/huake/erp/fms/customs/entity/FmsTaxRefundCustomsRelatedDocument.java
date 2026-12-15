package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单与系统报关单证、发票存根的单据级关联关系。
 *
 * <p>该表只描述报关单与外部单据的关系，不承载商品匹配、配单数量或金额。</p>
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_related_document")
public class FmsTaxRefundCustomsRelatedDocument extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("退税电子报关单主表ID")
    private Long customsDeclarationId;

    @ApiModelProperty("关联类型：系统报关单证、销项发票存根、进项发票存根")
    private String relationType;

    @ApiModelProperty("关联目标单据ID")
    private Long relationId;

    @ApiModelProperty("来源业务单据ID，如销项发票业务ID、进项发票业务ID")
    private Long sourceDocumentId;

    @ApiModelProperty("关联目标单据编号")
    private String relationNo;

    @ApiModelProperty("来源销售订单ID")
    private Long sourceSalesOrderId;

    @ApiModelProperty("来源合同协议号")
    private String sourceContractNo;

    @ApiModelProperty("展示顺序")
    private Integer sortNo;
}
