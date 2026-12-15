package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 客户与标签关联表
 *
 * @author lw
 * @version 1.0
 * @since 2024-12-23
 */
@Getter
@Setter
@ToString
@TableName("crm_customer_tag")
@ApiModel("客户与标签关联表")
public class CrmCustomerTag implements Serializable {

    private static final long serialVersionUID = -5050230961938201513L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 客户标签Id(辅助资料)
     */
    @ApiModelProperty("客户标签Id")
    private Long customerTag;

    @ApiModelProperty("客户标签名称")
    private String customerTagName;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
