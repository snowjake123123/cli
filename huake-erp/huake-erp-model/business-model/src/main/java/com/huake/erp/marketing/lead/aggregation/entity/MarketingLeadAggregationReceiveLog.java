package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
 * 线索聚合接收日志
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@TableName(value = "marketing_lead_aggregation_receive_log")
@ApiModel(value = "MarketingLeadAggregationReceiveLog", description = "线索聚合接收日志")
public class MarketingLeadAggregationReceiveLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 6897807257790889842L;

    @TableId(value = "log_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("接收日志ID")
    private Long logId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("接收线索ID")
    private Long receiveId;

    @ApiModelProperty("接收状态：1成功 2失败")
    private Integer status;

    @ApiModelProperty("失败原因：1官网Token错误 2Webhook ID不存在 3限流错误 4系统错误 5白名单错误 6抖音来客Token获取失败 7抖音来客接口失败 8字段解密失败 9拉取配置缺失")
    private Integer failReason;

    @ApiModelProperty("错误信息")
    private String errorMessage;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("接收时间")
    private Date receiveTime;

    @ApiModelProperty("请求IP")
    private String requestIp;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
