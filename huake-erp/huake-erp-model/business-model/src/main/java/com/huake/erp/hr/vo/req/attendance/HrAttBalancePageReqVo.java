package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 假期余额分页查询请求。
 *
 * <p>行=员工、列=启用且限额假期动态列（PRD 3.4.13.1）；筛选仅保留人员（keyword 继承）与部门，
 * 假期列不作为筛选条件。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("假期余额分页查询请求")
public class HrAttBalancePageReqVo extends PageVO {

    /**
     * 部门ID（主部门筛选），空=全部
     */
    @ApiModelProperty("部门ID（主部门筛选），空=全部")
    private Long deptId;
}
