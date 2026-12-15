package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 假期余额分页响应。
 *
 * <p>行=员工，单元格只显示剩余数量，不展示可用/冻结/已用拆分；数值为展示口径（天/小时），
 * 与列头 {@link HrAttBalanceColumnVo} 顺序一一对应（PRD 3.4.13.1）。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("假期余额分页响应")
public class HrAttBalancePageRespVo {

    /**
     * 用户ID
     */
    @ApiModelProperty("用户ID")
    private Long userId;

    /**
     * 员工档案ID，余额页按员工档案分页，该字段有值。
     */
    @ApiModelProperty("员工档案ID")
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
     * 是否已关联员工档案（未关联时入职日期与首次参加工作时间显示“-”，PRD 3.4.13.1）
     */
    @ApiModelProperty("是否已关联员工档案（未关联时两个日期显示“-”）")
    private Boolean employeeFileLinked;

    /**
     * 主部门名称
     */
    @ApiModelProperty("主部门名称")
    private String deptName;

    /**
     * 入职日期
     */
    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    /**
     * 首次参加工作时间
     */
    @ApiModelProperty("首次参加工作时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date firstWorkDate;

    /**
     * 各假期剩余数量单元格，顺序与 columns 一致，值为展示口径（天/小时）
     */
    @ApiModelProperty("各假期剩余数量单元格，顺序与 columns 一致，值为展示口径（天/小时）")
    private List<BalanceCell> cells;

    /**
     * 单个假期剩余数量单元格。
     *
     * @author lwk
     * @since 2026-09-09
     */
    @Getter
    @Setter
    @ApiModel("假期余额单元格")
    public static class BalanceCell {

        /**
         * 假期类型ID（hr_att_leave_type.id）
         */
        @ApiModelProperty("假期类型ID")
        private Long leaveTypeId;

        /**
         * 剩余数量（展示口径：天/小时，按列头 unitLabel 解释）
         */
        @ApiModelProperty("剩余数量（展示口径：天/小时，按列头 unitLabel 解释）")
        private BigDecimal remainValue;
    }
}
