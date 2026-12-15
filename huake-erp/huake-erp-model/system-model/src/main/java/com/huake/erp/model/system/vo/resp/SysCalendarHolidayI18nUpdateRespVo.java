package com.huake.erp.model.system.vo.resp;

import com.google.common.collect.Lists;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 日历节日国际化更新返回VO
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCalendarHolidayI18nUpdateRespVo", description = "日历节日国际化更新返回VO")
public class SysCalendarHolidayI18nUpdateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3616532315816961746L;

    @ApiModelProperty("更新数量")
    private Integer updatedCount = 0;

    @ApiModelProperty("跳过数量")
    private Integer skippedCount = 0;

    @ApiModelProperty("失败项")
    private List<String> failedItems = Lists.newArrayList();
}
