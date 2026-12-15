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
 * 线索聚合导入记录
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@TableName(value = "marketing_lead_aggregation_import_record")
@ApiModel(value = "MarketingLeadAggregationImportRecord", description = "线索聚合导入记录")
public class MarketingLeadAggregationImportRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = -7374040326632866827L;

    @TableId(value = "record_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("导入记录ID")
    private Long recordId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("接收原始数据ID")
    private Long receiveId;

    @ApiModelProperty("来源名称快照")
    private String sourceNameSnapshot;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;

    @ApiModelProperty("线索或客户名称")
    private String leadName;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("邮箱")
    private String contactEmail;

    @ApiModelProperty("导入至")
    private Integer importTarget;

    @ApiModelProperty("导入结果：0待处理 1成功 2重复 3分配失败 4失败")
    private Integer resultStatus;

    @ApiModelProperty("业务类型：1线索 2客户")
    private Integer businessType;

    @ApiModelProperty("生成的线索ID或客户ID")
    private Long businessId;

    @ApiModelProperty("生成的线索编码或客户编码")
    private String businessCode;

    @ApiModelProperty("实际分配人或部门ID")
    private Long assignToId;

    @ApiModelProperty("实际分配人或部门名称")
    private String assignToName;

    @ApiModelProperty("失败原因")
    private String failReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("导入时间")
    private Date importTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("处理完成时间")
    private Date processedTime;

    @ApiModelProperty("消费重试次数")
    private Integer retryCount;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private Long createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;
}
