package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-07-19
 */
@Getter
@Setter
@TableName("crm_open_pool_dept_relation")
@ApiModel(value = "CrmOpenPoolDeptRelation对象", description = "客户部门关系表")
public class CrmOpenPoolDeptRelation  implements Serializable {

    /**
     * 黑名单主键id
     */
    @ApiModelProperty(value = "公海池主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField(value = "customer_id")
    private Long customerId;

    /**
     * 部门id
     */
    @ApiModelProperty(value = "部门id")
    @TableField(value = "dept_id")
    private Long deptId;
}
