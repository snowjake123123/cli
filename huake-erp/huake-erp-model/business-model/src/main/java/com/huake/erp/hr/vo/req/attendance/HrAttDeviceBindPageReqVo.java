package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 设备绑定分页查询请求。
 *
 * <p>模糊搜索复用 {@link PageVO#getKeyword()}（员工姓名、设备摘要）。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("设备绑定分页查询请求")
public class HrAttDeviceBindPageReqVo extends PageVO {

    /**
     * 按有效、失效或解绑状态多选筛选，未传或空集合查询全部状态。
     */
    @ApiModelProperty(value = "状态多选筛选：1有效 2已失效（离职或用户禁用） 3已解绑，未传或空集合查全部", example = "[1,2]")
    private List<Integer> statuses;
}
