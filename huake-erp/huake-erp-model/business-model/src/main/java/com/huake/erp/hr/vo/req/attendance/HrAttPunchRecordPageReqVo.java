package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 本人打卡事实分页请求。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP本人打卡事实分页请求")
public class HrAttPunchRecordPageReqVo extends PageVO {

    @ApiModelProperty("开始业务日期")
    private Date startDate;

    @ApiModelProperty("结束业务日期")
    private Date endDate;

    @ApiModelProperty("事件类型：1上班 2下班 3补卡")
    private Integer eventType;
}
