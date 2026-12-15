package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 目标变更记录表
 *
 * @author lwk
 * @date 2025/11/18
 */
@Setter
@Getter
@TableName("sale_quota_edit_record")
@ApiModel(value = "SaleQuotaEditRecord对象", description = "目标变更记录表")
public class SaleQuotaEditRecord implements Serializable {
    @Serial
    private static final long serialVersionUID = -1972430429982460214L;

    @ApiModelProperty(value = "记录id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "被修改的数据id")
    private Long dataId;
    
    @ApiModelProperty(value = "月份1-12，年度0")
    private Integer month;
    
    @ApiModelProperty(value = "目标类型： 1业绩 2挑战")
    private Integer quotaType;

    @ApiModelProperty(value = "修改前值")
    private String beforeEdit;

    @ApiModelProperty(value = "修改后值")
    private String afterEdit;

    @ApiModelProperty(value = "操作id")
    private Long operateBy;
    @TableField(exist = false)
    private String operateName;

    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
    private Long orgId;


}
