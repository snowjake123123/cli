package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 假期余额"修改余额"弹窗回显（PRD 3.4.13.3 弹窗字段：假期类型/修改方式/修改数量/发放日期/过期日期/说明）。
 *
 * <p>返回弹窗所需回显数据：假期类型（只读）、发放日期（默认），过期日期为按规则自动计算的只读值，
 * 修改方式/数量/说明由前端初始化，其中修改数量单位取 unitLabel。过期日期在前端修改发放日期后
 * 由独立接口 {@code /expire-date} 实时刷新。</p>
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("假期余额修改余额弹窗回显")
public class HrAttBalanceBatchDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("批次ID（发放记录行入口定位；顶部按假期入口时可为空）")
    private Long id;

    @ApiModelProperty("假期类型ID（hr_att_leave_type.id）")
    private Long leaveTypeId;

    @ApiModelProperty("假期名称（只读）")
    private String leaveName;

    @ApiModelProperty("数值单位标签：天/小时（修改数量后缀）")
    private String unitLabel;

    @ApiModelProperty("发放日期（默认值：批次发放日期或今天）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date grantDate;

    @ApiModelProperty("过期日期（按假期规则+发放日期自动计算的只读值，空=持续累计）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expireDate;

    @ApiModelProperty("说明（批次行修改时回显原说明，顶部新增时为空）")
    private String remark;

    @ApiModelProperty("调整方向：1增加 2减少；仅管理员手动调整形成的批次")
    private Integer adjustType;
    /**
     * 发放数量（分钟）
     */
    @ApiModelProperty("发放数量（分钟）")
    private Integer totalMinutes;
}