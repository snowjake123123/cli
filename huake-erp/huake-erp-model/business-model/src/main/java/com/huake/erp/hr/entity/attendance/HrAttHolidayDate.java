package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤节假日日期明细。
 *
 * <p>holiday_id 指向 hr_att_holiday.id（节假日主键）。
 * date_kind=1 节假日 2 调休上班日 3 休息日；同一节假日内同一天不可重复（uk 兜底）。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName(value = "hr_att_holiday_date", autoResultMap = true)
@ApiModel("行政考勤节假日日期明细")
public class HrAttHolidayDate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("节假日ID（hr_att_holiday.id）")
    private Long holidayId;

    @ApiModelProperty("日期")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date holidayDate;

    /**
     * 日期性质：1节假日 2调休上班日 3休息日。
     */
    @ApiModelProperty("日期性质：1节假日 2调休上班日 3休息日")
    private Integer dateKind;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
    /**
     * 日期查询附带的节假日名称，不冗余落在日历日期明细。
     */
    @TableField(exist = false)
    @ApiModelProperty("关联节假日名称，仅查询组装")
    private String holidayName;
}
