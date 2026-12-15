package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤假期适用人员条件组（组内为且，组间为或）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_scope_group")
@ApiModel("行政考勤假期适用人员条件组")
public class HrAttLeaveScopeGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("假期类型版本行ID（随版本行复制）")
    private Long leaveTypeId;

    @ApiModelProperty("条件组序号，组间为或")
    private Integer groupNo;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
