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
 * 线索聚合接收原始数据
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "marketing_lead_aggregation_receive_lead")
@ApiModel(value = "MarketingLeadAggregationReceiveLead", description = "线索聚合接收原始数据")
public class MarketingLeadAggregationReceiveLead extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1514500674052792524L;

    @TableId(value = "receive_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("接收线索ID")
    private Long receiveId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("接收日志ID")
    private Long receiveLogId;

    @ApiModelProperty("平台线索ID或官网提交唯一ID")
    private String platformLeadId;

    @ApiModelProperty("原始数据JSON")
    private String rawPayload;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("接收时间")
    private Date receiveTime;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
