package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Getter
@Setter
@ApiModel(value = "员工转正申请修改")
public class HrEmployeeRegularApplyUpdateVo {

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("申请转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyRegularDate;

    @ApiModelProperty("转正事由")
    private String regularReason;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReqs;
}
