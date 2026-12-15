package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 操作日志查询请求。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("操作日志查询请求")
public class HrAttOperationLogReqVo extends PageVO {

    @ApiModelProperty("模块：1基础设置 2考勤组 3班次设置 4假期设置 5加班规则 6节假日 7防作弊")
    private List<Integer> modules;

    @ApiModelProperty("动作：1新增 2修改 3删除 4启用 5停用 6解绑")
    private Integer action;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作时间起始（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("操作时间截止（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("组织ID（由 Service 补齐）")
    private Long orgId;
}
