package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2026-07-06
 */

@Data
@TableName("wms_declaration_documents_sale_rel")
@ApiModel(value = "报关单销售关联关系")
public class WmsDeclarationDocumentsSaleRel {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("自增主键")
    private Long id;

    @ApiModelProperty("报关单主键，关联主表wms_declaration_documents_base")
    private Long documentId;

    @ApiModelProperty("销售订单ID")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编号")
    private String saleOrderNo;

    @ApiModelProperty("销售订单类型：12-内销订单，13-出口订单")
    private Integer saleOrderType;

    @ApiModelProperty("销售单制单人id，无数据默认-1")
    private Long preparedBy;

    @ApiModelProperty("销售单制单人名称，无数据默认空串")
    private String preparedName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
