package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户统计记录表表
 *
 * @author heyangyang
 * @since 2023-08-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("crm_stat_operation_record")
public class CrmStatOperationRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "stat_operation_record_id", type = IdType.ASSIGN_ID)
    private Long statOperationRecordId;

    /**
     * 用户id
     */
    @ApiModelProperty(value = "用户id")
    private Long userId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 操作类型 0 领取客户 1 释放客户 2 强开客户
     */
    @ApiModelProperty(value = "操作类型 0 领取客户 1 释放客户 2 强开客户")
    private Integer operationType;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
