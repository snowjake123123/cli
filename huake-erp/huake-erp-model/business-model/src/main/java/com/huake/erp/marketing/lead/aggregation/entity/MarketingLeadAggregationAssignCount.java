package com.huake.erp.marketing.lead.aggregation.entity;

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
 * 线索聚合分配计数
 *
 * @author 杨海生
 * @since 2026-06-18
 */
@Getter
@Setter
@TableName(value = "marketing_lead_aggregation_assign_count")
@ApiModel(value = "MarketingLeadAggregationAssignCount", description = "线索聚合分配计数")
public class MarketingLeadAggregationAssignCount implements Serializable {

    @Serial
    private static final long serialVersionUID = 3078405389287289749L;

    @TableId(value = "assign_count_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("分配计数ID")
    private Long assignCountId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("分配类型：1分管人 2部门")
    private Integer assignType;

    @ApiModelProperty("已分配次数")
    private Long assignCount;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private Long createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("逻辑删除标志")
    private Integer deleteFlag;
}
