package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 管理员调整单个考勤节点请求。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("管理员调整单个考勤节点请求")
public class HrAttRecordNodeAdjustReqVo {

    @NotNull
    @ApiModelProperty("节点ID")
    private Long nodeId;

    @ApiModelProperty("实际时间")
    private Date actualTime;

    @NotNull
    @ApiModelProperty("节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;
}
