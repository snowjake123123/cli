package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 班次分页查询请求。
 *
 * <p>模糊搜索复用 {@link PageVO#getKeyword()}（班次名称）；
 * 日期类型为静态漏斗，前端固定选项后走多选过滤。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次分页查询请求")
public class HrAttShiftPageReqVo extends PageVO {

    @ApiModelProperty("静态漏斗-日期类型多选：1工作日 2休息日")
    private List<Integer> dateTypes;

    @ApiModelProperty("数据范围：1我的 2团队")
    private Integer scope;
}
