package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户收藏与用户关联信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Getter
@Setter
@ToString
@TableName("crm_customer_favorites")
@ApiModel("客户收藏与用户关联信息实体类")
public class CrmCustomerFavourite implements Serializable {

    @Serial
    private static final long serialVersionUID = 1676979248500321807L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("user_id")
    @ApiModelProperty("用户id")
    private Long userId;

    @TableField(exist = false)
    @ApiModelProperty("用户姓名")
    private String userName;

    @TableField("customer_id")
    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户id")
    private Long tenantId;

}
