package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 出口订单分析表请求参数
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizExportOrderStatisticReqVo extends PermissionParamVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("按部门过滤")
    private List<Long> deptIds;

    @ApiModelProperty("按人员过滤")
    private List<Long> userIds;

    @ApiModelProperty(value = "同比开始时间", hidden = true)
    private Date startDateYear;

    @ApiModelProperty(value = "同比结束时间", hidden = true)
    private Date endDateYear;

    @ApiModelProperty(value = "环比开始时间", hidden = true)
    private Date startDateChain;

    @ApiModelProperty(value = "环比结束时间", hidden = true)
    private Date endDateChain;
}
