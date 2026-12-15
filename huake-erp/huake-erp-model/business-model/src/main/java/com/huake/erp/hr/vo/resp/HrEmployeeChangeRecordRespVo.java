package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 员工异动记录响应VO
 *
 * @author jiangzc
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel(value = "HrEmployeeChangeRecordRespVo对象", description = "员工异动记录")
public class HrEmployeeChangeRecordRespVo {

    @ApiModelProperty("行号")
    private Integer rowNum;

    @ApiModelProperty("异动日期：入职单-入职日期，转正单-申请单转正日期，调动单-生效日期，离职单-离职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date changeDate;

    @ApiModelProperty("异动类型：入职、转正、调岗、晋升、降级、离职；调动类型为空或未知时返回调动")
    private String changeType;

    @ApiModelProperty("调动申请单的原始类型，仅调动单返回：1-调岗、2-晋升、3-降级")
    private Integer transferType;

    @ApiModelProperty("异动前所属部门，仅调动单有值，空显示-")
    private String beforeDeptName;

    @ApiModelProperty("异动前所属岗位，仅调动单有值，空显示-")
    private String beforePostName;

    @ApiModelProperty("异动后所属部门，仅调动单有值，空显示-")
    private String afterDeptName;

    @ApiModelProperty("异动后所属岗位，仅调动单有值，空显示-")
    private String afterPostName;

    @ApiModelProperty("异动备注：申请单备注信息")
    private String remark;

    @ApiModelProperty("关联申请单编号")
    private String applyCode;

    @ApiModelProperty("关联申请人姓名")
    private String applyUserName;
}
