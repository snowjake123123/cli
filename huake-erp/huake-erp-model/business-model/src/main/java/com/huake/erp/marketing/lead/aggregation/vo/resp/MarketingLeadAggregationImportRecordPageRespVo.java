package com.huake.erp.marketing.lead.aggregation.vo.resp;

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
 * 线索聚合导入记录分页响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationImportRecordPageRespVo", description = "线索聚合导入记录分页响应")
public class MarketingLeadAggregationImportRecordPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7646327046362440124L;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源是否已删除")
    private Boolean sourceDeletedFlag;

    @ApiModelProperty("来源平台枚举数字")
    private Integer sourcePlatform;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;

    @ApiModelProperty("是否存在原始数据")
    private Boolean hasRawData;

    @ApiModelProperty("线索名称")
    private String leadName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("导入至枚举数字")
    private Integer importTarget;

    @ApiModelProperty("导入结果枚举数字")
    private Integer resultStatus;

    @ApiModelProperty("分配给名称，用于展示分配人员或部门")
    private String assignToName;

    @ApiModelProperty("失败原因")
    private String failReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("导入时间")
    private Date importTime;
}
