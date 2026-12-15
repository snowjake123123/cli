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
 * 行政考勤假期发放规则（普通假/年假限额时 1:1；调休假仅有效期；产假/产检假无）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_grant_rule")
@ApiModel("行政考勤假期发放规则")
public class HrAttLeaveGrantRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("假期类型版本行ID（随版本行复制）")
    private Long leaveTypeId;

    @ApiModelProperty("发放周期：1年 2月，年假固定年")
    private Integer grantPeriod;

    @ApiModelProperty("周期开始时间：1入职日期 2指定日期")
    private Integer periodStartType;

    @ApiModelProperty("指定日期的月份，年周期时填写")
    private Integer periodStartMonth;

    @ApiModelProperty("指定日期的日，1~31")
    private Integer periodStartDay;

    @ApiModelProperty("发放数量：1固定额度 2按照司龄 3按照工龄")
    private Integer grantQtyType;

    @ApiModelProperty("固定额度（跟随假期时长单位显示值），0~9999，步长0.5")
    private BigDecimal fixedQty;

    @ApiModelProperty("取整规则：1不取整 2向下取整 3向上取整 4四舍五入")
    private Integer roundMode;

    @ApiModelProperty("有效期：1发放周期结束后失效 2每年指定日期失效 3到期累计")
    private Integer validType;

    @ApiModelProperty("周期结束后处理：1到期立即失效 2余额延长N天后失效")
    private Integer expireHandle;

    @ApiModelProperty("余额延长失效天数，1~365")
    private Integer expireDelayDays;

    @ApiModelProperty("每年指定日期失效的月份")
    private Integer expireMonth;

    @ApiModelProperty("每年指定日期失效的日")
    private Integer expireDay;

    @ApiModelProperty("累计上限开关：0关闭 1开启")
    private Integer carryLimitFlag;

    @ApiModelProperty("累计上限（天），>0，单位固定天")
    private Integer carryLimitDays;

    @ApiModelProperty("新员工折算方式：1全额发放 2按日折算")
    private Integer newEmpGrantType;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @ApiModelProperty("修改时间")
    private Date updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
