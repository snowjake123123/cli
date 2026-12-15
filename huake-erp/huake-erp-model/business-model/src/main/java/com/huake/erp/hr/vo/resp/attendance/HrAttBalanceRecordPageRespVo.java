package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 假期余额发放记录分页响应（PRD 3.4.13.3）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("假期余额发放记录分页响应")
public class HrAttBalanceRecordPageRespVo {

    /**
     * 批次ID
     */
    @ApiModelProperty("批次ID")
    private Long id;

    /**
     * 用户ID
     */
    @ApiModelProperty("用户ID")
    private Long userId;

    /**
     * 员工档案ID，余额归属标识；无员工档案的历史账号记录为空。
     */
    @ApiModelProperty("员工档案ID，余额归属标识")
    private Long employeeId;

    /**
     * 员工编号
     */
    @ApiModelProperty("员工编号")
    private String employeeNo;

    /**
     * 姓名（实时）
     */
    @ApiModelProperty("姓名（实时）")
    private String userName;

    /**
     * 假期类型ID（每行按其所属假期换算展示值，同页多假期各自单位）
     */
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 假期名称（当前设置）
     */
    @ApiModelProperty("假期名称（当前设置）")
    private String leaveName;

    /**
     * 数值单位标签：天／小时（半天制固定为「天」，PRD 3.4.13.1）
     */
    @ApiModelProperty("数值单位标签：天/小时")
    private String unitLabel;

    /**
     * 发放周期标识
     */
    @ApiModelProperty("发放周期标识")
    private String periodKey;

    /**
     * 发放数量（展示口径：天／小时，按 unitLabel 解释）
     */
    @ApiModelProperty("发放数量（展示口径：天/小时）")
    private BigDecimal totalValue;

    /**
     * 已使用数量（当前净消费，扣除退回并计入消费迁移；天／小时）
     */
    @ApiModelProperty("已使用数量（净消费，已扣除退回并计入消费迁移；单位：天/小时）")
    private BigDecimal usedValue;

    /**
     * 已冻结数量（展示口径：天／小时）
     */
    @ApiModelProperty("已冻结数量（展示口径：天/小时）")
    private BigDecimal frozenValue;

    /**
     * 已过期数量（展示口径：天／小时）
     */
    @ApiModelProperty("已过期数量（展示口径：天/小时）")
    private BigDecimal expiredValue;

    /**
     * 已调减数量（展示口径：天／小时）
     */
    @ApiModelProperty("已调减数量（展示口径：天/小时）")
    private BigDecimal adjustedValue;

    /**
     * 已退回数量（展示口径：天／小时）
     */
    @ApiModelProperty("已退回数量（展示口径：天/小时）")
    private BigDecimal refundValue;

    /**
     * 剩余数量（展示口径）=发放-净消费-冻结-过期-调减
     */
    @ApiModelProperty("剩余数量（展示口径：天/小时）=发放-净消费-冻结-过期-调减")
    private BigDecimal remainValue;

    /**
     * 状态：1已撤回 2生效中
     */
    @ApiModelProperty("状态：1已撤回 2生效中")
    private Integer status;

    /**
     * 状态名称
     */
    @ApiModelProperty("状态名称")
    private String statusName;

    /**
     * 发放日期
     */
    @ApiModelProperty("发放日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date grantDate;

    /**
     * 过期日期，空=持续累计
     */
    @ApiModelProperty("过期日期，空=持续累计")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expireDate;

    /**
     * 发放来源：1系统发放 2手动发放 3加班转入 4导入 5退回
     */
    @ApiModelProperty("发放来源：1系统发放 2手动发放 3加班转入 4导入 5退回")
    private Integer source;

    /**
     * 发放来源名称
     */
    @ApiModelProperty("发放来源名称")
    private String sourceName;

    /**
     * 说明
     */
    @ApiModelProperty("说明")
    private String remark;

    // ==================== 内部字段：数据库原始分钟，仅用于换算展示值与计算剩余，不对外输出 ====================

    /**
     * 发放数量（分钟，内部：换算为 totalValue）
     */
    @JsonIgnore
    private Integer totalMinutes;

    /**
     * 已使用数量（分钟，内部：换算为 usedValue）
     */
    @JsonIgnore
    private Integer usedMinutes;

    /**
     * 已冻结数量（分钟，内部：换算为 frozenValue）
     */
    @JsonIgnore
    private Integer frozenMinutes;

    /**
     * 已过期数量（分钟，内部：换算为 expiredValue）
     */
    @JsonIgnore
    private Integer expiredMinutes;

    /**
     * 已调减数量（分钟，内部：换算为 adjustedValue）
     */
    @JsonIgnore
    private Integer adjustedMinutes;

    /**
     * 已退回数量（分钟，内部：换算为 refundValue）
     */
    @JsonIgnore
    private Integer refundMinutes;

    /**
     * 剩余数量（分钟，内部：换算为 remainValue）
     */
    @JsonIgnore
    private Integer remainMinutes;
}
