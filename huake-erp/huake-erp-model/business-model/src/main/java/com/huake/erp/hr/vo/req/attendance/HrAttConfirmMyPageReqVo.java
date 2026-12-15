package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

/**
 * 本人考勤确认记录分页查询参数。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@ApiModel("本人考勤确认记录分页查询参数")
public class HrAttConfirmMyPageReqVo extends PageVO {

    /**
     * 沿用公共关键字去除首尾空白的规则。
     */
    @Override
    @ApiModelProperty("搜索关键字，模糊匹配确认单名称或考勤月份；为空时不筛选")
    public String getKeyword() {
        return super.getKeyword();
    }
}
