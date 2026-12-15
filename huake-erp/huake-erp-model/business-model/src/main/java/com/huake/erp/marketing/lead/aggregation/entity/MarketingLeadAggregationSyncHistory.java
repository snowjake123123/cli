package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 线索聚合同步历史记录
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "marketing_lead_aggregation_sync_history")
@ApiModel(value = "MarketingLeadAggregationSyncHistory", description = "线索聚合同步历史记录")
public class MarketingLeadAggregationSyncHistory extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8768064700935894682L;

    @TableId(value = "history_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("同步历史记录ID")
    private Long historyId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("同步成功时间")
    private Date syncSuccessTime;
}
