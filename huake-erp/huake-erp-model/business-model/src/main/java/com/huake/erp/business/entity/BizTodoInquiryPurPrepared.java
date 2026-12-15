package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 待询价列表采购询价人关联表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-08-26
 */
@Getter
@Setter
@TableName("biz_todo_inquiry_pur_prepared")
@ApiModel("待询价列表采购询价人关联表")
public class BizTodoInquiryPurPrepared implements Serializable {
    @Serial
    private static final long serialVersionUID = -2149051502304116620L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("prepared_by")
    @ApiModelProperty("采购询价人ID")
    private Long preparedBy;

    @TableField(exist = false)
    @ApiModelProperty("采购询价人名称")
    private String preparedName;

    @TableField("sale_inquiry_product_id")
    @ApiModelProperty("销售询价产品主键ID")
    private Long saleInquiryProductId;

    @TableField("tenant_id")
    @ApiModelProperty("租户id")
    private Long tenantId;

}
