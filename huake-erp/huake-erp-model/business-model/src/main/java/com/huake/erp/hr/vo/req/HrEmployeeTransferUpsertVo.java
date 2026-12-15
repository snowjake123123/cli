package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 员工调动新增修改参数
 *
 * @author lwk
 * @since 2026-05-18
 */
@Data
@ApiModel("员工调动新增修改参数")
public class HrEmployeeTransferUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1030198055892754140L;

    @ApiModelProperty("申请ID")
    private Long id;

    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 7-顾问 8-其他")
    private Integer employeeType;

    @ApiModelProperty("调前岗位ID")
    private Long postId;

    @ApiModelProperty("调前岗位名称")
    private String postName;

    @ApiModelProperty("调前部门ID")
    private Long deptId;

    @ApiModelProperty("调前部门名称")
    private String deptName;

    @ApiModelProperty("调动类型")
    private Integer transferType;

    @ApiModelProperty("生效日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date effectDate;

    @ApiModelProperty("调后部门ID")
    private Long afterDeptId;

    @ApiModelProperty("调后部门名称")
    private String afterDeptName;

    @ApiModelProperty("调后岗位ID")
    private Long afterPostId;

    @ApiModelProperty("调后岗位名称")
    private String afterPostName;

    @ApiModelProperty("调动事由")
    private String reason;

    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @ApiModelProperty("附件")
    private List<BizFileReq> fileReqs;
}
