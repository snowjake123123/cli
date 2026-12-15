package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-07-01
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "tenant_quota")
@ApiModel(value = "TenantQuota", description = "租户配额余量表")
public class TenantQuota {

    @ApiModelProperty("主键")
    @TableId
    private Long quotaId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("可用次数")
    private Long availableCount;

    @ApiModelProperty("最后更新人")
    private String operatorName;

    @ApiModelProperty("最后更新时间")
    private Date updateTime;
}
