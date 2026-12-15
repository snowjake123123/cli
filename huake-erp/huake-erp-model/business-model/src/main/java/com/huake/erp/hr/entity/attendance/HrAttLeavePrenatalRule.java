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
 * 行政考勤产检假月份规则（区间连续无重叠，仅一条「及以上」）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_prenatal_rule")
@ApiModel("行政考勤产检假月份规则")
public class HrAttLeavePrenatalRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("假期类型版本行ID（随版本行复制）")
    private Long leaveTypeId;

    @ApiModelProperty("起始怀孕月份（含）")
    private Integer fromMonth;

    @ApiModelProperty("结束怀孕月份（不含），空表示「及以上」")
    private Integer toMonth;

    @ApiModelProperty("该区间可享天数")
    private Integer entitledDays;

    /**
     * 其中计入产假的天数。
     */
    @ApiModelProperty("其中计入产假的天数")
    private Integer intoMaternityDays;

    @ApiModelProperty("排序号，按起始月份升序")
    private Integer sortNo;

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

    /**
     * 判断孕月是否落在左闭右开区间。
     *
     * @param month 怀孕月份
     * @return 是否命中本段
     */
    public boolean containsMonth(int month) {
        return fromMonth != null && fromMonth <= month && (toMonth == null || month < toMonth);
    }
}
