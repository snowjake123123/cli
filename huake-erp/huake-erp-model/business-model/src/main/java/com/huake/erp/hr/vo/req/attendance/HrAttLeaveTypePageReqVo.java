package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 假期类型分页查询请求。
 *
 * <p>模糊搜索复用 {@link PageVO#getKeyword()}（假期名称）；
 * 模板类型/是否限额/状态为静态漏斗。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期类型分页查询请求")
public class HrAttLeaveTypePageReqVo extends PageVO {

    @ApiModelProperty("静态漏斗-模板类型多选：1普通假 2年假 3产假 4产检假 5调休假")
    private List<Integer> templateTypes;

    @ApiModelProperty("静态漏斗-是否限额多选：0否 1是")
    private List<Integer> limitFlags;

    @ApiModelProperty("静态漏斗-状态多选：1停用 2启用")
    private List<Integer> statuses;
}
