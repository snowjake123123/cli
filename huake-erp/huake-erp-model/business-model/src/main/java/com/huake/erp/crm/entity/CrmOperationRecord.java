package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户操作记录表
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Getter
@Setter
@TableName("crm_operation_record")
@ApiModel(value = "CrmOperationRecord对象", description = "客户操作记录表")
public class CrmOperationRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 记录id
     */
    @ApiModelProperty(value = "记录id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 操作人id
     */
    @ApiModelProperty(value = "操作人id")
    private Long userId;

    /**
     * 操作人名称
     */
    @ApiModelProperty(value = "操作人名称")
    private String userName;

    /**
     * 操作类型
     */
    @ApiModelProperty(value = "操作类型")
    private Integer typeValue;

    /**
     * 操作类型
     */
    @ApiModelProperty(value = "操作类型")
    private String type;

    /**
     * 操作原因
     */
    @ApiModelProperty(value = "操作原因")
    private String reason;

    /**
     * 操作时间
     */
    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
