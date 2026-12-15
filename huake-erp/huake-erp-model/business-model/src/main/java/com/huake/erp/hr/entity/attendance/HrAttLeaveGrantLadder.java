package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤假期发放数量阶梯（司龄/工龄区间，最多20行，末行为「及以上」）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_grant_ladder")
@ApiModel("行政考勤假期发放数量阶梯")
public class HrAttLeaveGrantLadder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("发放规则ID（随假期类型版本行复制）")
    private Long ruleId;

    @ApiModelProperty("区间起始年数，首行须为0")
    private Integer minYears;

    @ApiModelProperty("区间结束年数，空表示「及以上」")
    private Integer maxYears;

    @ApiModelProperty("该区间发放数量（跟随假期时长单位显示值），0~9999，步长0.5")
    private BigDecimal qty;

    @ApiModelProperty("排序号，按起点升序")
    private Integer sortNo;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
