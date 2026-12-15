package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务报表-更新记录
 *
 * @author xiaokang
 * @since 2025-04-10
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("业务报表-更新记录")
@TableName("biz_report_statistic_update_record")
public class BizReportStatisticUpdateRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 439084597259530949L;

    @TableId
    private Long id;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "报表类型")
    private Integer reportType;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "数据更新时间 latest_update_time ")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date latestUpdateTime;

}