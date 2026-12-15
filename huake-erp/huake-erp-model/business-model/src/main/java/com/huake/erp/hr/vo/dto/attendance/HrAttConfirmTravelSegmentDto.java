package com.huake.erp.hr.vo.dto.attendance;

import com.alibaba.fastjson2.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 有效出差申请的行程半日区间。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmTravelSegmentDto {
    @JSONField(serialize = false)
    @ApiModelProperty("批量查询所属用户，仅内部归集，不参与既有事实哈希")
    private Long userId;
    @ApiModelProperty("开始日期")
    private Date startDate;
    @ApiModelProperty("开始半日")
    private Integer startHalf;
    @ApiModelProperty("结束日期")
    private Date endDate;
    @ApiModelProperty("结束半日")
    private Integer endHalf;
}
