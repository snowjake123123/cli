package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户交接记录表
 *
 * @author heyangyang
 * @since 2023-03-20
 */
@Getter
@Setter
@TableName("crm_handover_record")
@ApiModel(value = "CrmHandoverRecord对象", description = "客户交接记录表")
public class CrmHandoverRecord implements Serializable {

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
     * 交接原因
     */
    @ApiModelProperty(value = "交接原因")
    private String reson;

    /**
     * 原人管人
     */
    @ApiModelProperty(value = "原人管人")
    private String originalPersonInCharge;

    /**
     * 现分管人
     */
    @ApiModelProperty(value = "现分管人")
    private String currentPersonInCharge;

    /**
     * 移交时间
     */
    @ApiModelProperty(value = "移交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date handoverTime;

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
