package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 节假日分页查询请求。
 *
 * <p>列表按年份切换展示（PRD 3.6.3），年份必填；
 * 模糊搜索复用 {@link PageVO#getKeyword()}（节日名称）。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("节假日分页查询请求")
public class HrAttHolidayPageReqVo extends PageVO {

    @NotNull(message = "{NotNull.HrAttHolidayPageReqVo.year}")
    @ApiModelProperty("所属年份（按开始日期归属）")
    private Integer year;

    @ApiModelProperty("静态漏斗-来源多选：1法定生成 2手动新建")
    private List<Integer> sources;

    @ApiModelProperty("静态漏斗-状态多选：1停用 2启用")
    private List<Integer> statuses;
}
