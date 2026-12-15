package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单关联下游产品id
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("biz_inq_sale_inquiry_product_relation")
@ApiModel(value = "InqSaleInquiryProductRelation对象", description = "销售询价单关联下游产品id")
public class InqSaleInquiryProductRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "product_relation_id", type = IdType.ASSIGN_ID)
    private Long productRelationId;

    /**
     * 关联id
     */
    @ApiModelProperty(value = "关联id")
    private Long relationId;

    /**
     * 销售询价单的产品id
     */
    @ApiModelProperty(value = "销售询价单的产品id")
    private Long pdInfoId;


}
