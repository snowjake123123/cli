package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.List;

/**
 * 当前组织法定节假日多年份生成请求。
 *
 * <p>数据来源为平台标准节假日库 co_holiday（国务院权威安排同步），
 * 未取得权威数据的年份不生成占位数据。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("法定节假日多年份生成请求")
public class HrAttHolidayGenerateReqVo {

    /**
     * 生成年份集合，不能为空；成员为正整数，重复年份按首次出现顺序去重。
     */
    @NotEmpty(message = "{NotEmpty.HrAttHolidayGenerateReqVo.years}")
    @ApiModelProperty(value = "生成年份集合，非空、成员为正整数；自动去重，任一年失败则整批回滚",
            example = "[2025,2026,2027]", required = true)
    private List<@NotNull(message = "{NotNull.HrAttHolidayGenerateReqVo.years}")
            @Positive(message = "{Positive.HrAttHolidayGenerateReqVo.years}") Integer> years;
}
