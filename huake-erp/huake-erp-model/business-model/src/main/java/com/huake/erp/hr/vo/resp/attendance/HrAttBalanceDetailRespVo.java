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
 * 假期余额详情响应（员工详情抽屉：顶部员工信息 + 假期页签，PRD 3.4.13.3）。
 *
 * <p>页签集合 = 当前启用且限额的假期 ∪ 存在余额批次事实的假期（含已停用，只读）；
 * 默认选中列表中最左侧的启用限额假期。发放记录由发放记录分页接口按页签假期单独查询。</p>
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("假期余额详情响应")
public class HrAttBalanceDetailRespVo {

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
     * 假期页签列表
     */
    @ApiModelProperty("假期页签列表")
    private List<BalanceTab> tabs;

    /**
     * 假期页签（当前及历史有余额事实的假期）。
     *
     * @author lwk
     * @since 2026-09-14
     */
    @Getter
    @Setter
    @ApiModel("假期余额页签")
    public static class BalanceTab {

        /**
         * 假期类型ID（hr_att_leave_type.id）
         */
        @ApiModelProperty("假期类型ID")
        private Long leaveTypeId;

        /**
         * 假期名称（当前设置）
         */
        @ApiModelProperty("假期名称（当前设置）")
        private String leaveName;

        /**
         * 请假时长单位：1天 2半天 3小时
         */
        @ApiModelProperty("请假时长单位：1天 2半天 3小时")
        private Integer durationUnit;

        /**
         * 数值单位标签：天/小时
         */
        @ApiModelProperty("数值单位标签：天/小时")
        private String unitLabel;

        /**
         * 可用余额（展示口径：天/小时）
         */
        @ApiModelProperty("可用余额（展示口径：天/小时）")
        private BigDecimal remainValue;

        /**
         * 是否已停用假期（只读页签，显示“已停用”，不可新增余额）
         */
        @ApiModelProperty("是否已停用假期（只读页签，显示“已停用”，不可新增余额）")
        private Boolean disabledLeave;

        /**
         * 是否默认选中（列表中最左侧的启用限额假期）
         */
        @ApiModelProperty("是否默认选中（列表中最左侧的启用限额假期）")
        private Boolean defaultSelect;
    }
}
