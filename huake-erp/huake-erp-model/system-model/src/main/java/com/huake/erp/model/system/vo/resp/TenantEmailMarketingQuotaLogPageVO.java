package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 租户邮件营销余量
 *
 * @author kimi
 * @since 2026-03-26
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "TenantEmailMarketingQuotaLogPageVO", description = "租户邮件营销余量")
public class TenantEmailMarketingQuotaLogPageVO {
    @ApiModelProperty("日志主键")
    private Long logId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("明细类型: 0 增量、1 减量、2消耗")
    private Integer logType;

    @ApiModelProperty("明细类型:  增量、 减量、消耗")
    private String logTypeName;
    
    @ApiModelProperty("活动主题")
    private String name;

    @ApiModelProperty("历史余量（变更前剩余次数）")
    private Long beforeCount;

    @ApiModelProperty("变化数量（正增负减）")
    private Long changeCount;

    @ApiModelProperty("操作人姓名（冗余字段）")
    private Long operator;
    
    @ApiModelProperty("操作人姓名（冗余字段）")
    private String operatorName;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;

    @ApiModelProperty("备注信息（活动主题）")
    private String remark;
}
