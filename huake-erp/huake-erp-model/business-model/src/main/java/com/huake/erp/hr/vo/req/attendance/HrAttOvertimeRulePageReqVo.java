package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

/**
 * 加班规则分页查询请求。
 *
 * <p>模糊搜索复用 {@link PageVO#getKeyword()}（规则名称）；工作日/休息日/节假日
 * 三列摘要与适用人群为聚合字段，分页后回填。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班规则分页查询请求")
public class HrAttOvertimeRulePageReqVo extends PageVO {
}
