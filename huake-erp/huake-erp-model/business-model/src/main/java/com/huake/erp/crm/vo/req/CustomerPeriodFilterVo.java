package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 高级搜索时间范围筛选条件（联系时间/日程日期/指导建议共用）
 * rangeType 见 {@link com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum}，
 * 自定义时由前端传 startDate/endDate（按日），其余选项由后端换算后回填 startDate/endDate
 *
 * @author heyangyang
 * @since 2026-09-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CustomerPeriodFilterVo", description = "CustomerPeriodFilterVo对象")
public class CustomerPeriodFilterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8149435183376031357L;

    /**
     * 时间范围类型 0 不限 1 近7天 2 近30天 3 本月 4 上月 5 近90天 6 自定义
     */
    @ApiModelProperty("时间范围类型 0 不限 1 近7天 2 近30天 3 本月 4 上月 5 近90天 6 自定义")
    private Integer rangeType;

    /**
     * 开始时间（自定义时前端传，其余选项由后端根据rangeType换算后回填）
     */
    @ApiModelProperty("开始时间（自定义时传，格式yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    /**
     * 结束时间（自定义时前端传，其余选项由后端根据rangeType换算后回填）
     */
    @ApiModelProperty("结束时间（自定义时传，格式yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    /**
     * 联系状态 0 全部 1 未联系 2 已联系（仅联系时间筛选使用）
     */
    @ApiModelProperty("联系状态 0 全部 1 未联系 2 已联系（仅联系时间筛选使用）")
    private Integer contactStatus;

    /**
     * rangeType 换算完成标记（同请求内多处入口重复调用 resolvePeriod 时防止自定义区间二次偏移，
     * JsonIgnore 保证只能由后端置位，不接收外部传值）
     */
    @JsonIgnore
    private boolean resolved;
}
