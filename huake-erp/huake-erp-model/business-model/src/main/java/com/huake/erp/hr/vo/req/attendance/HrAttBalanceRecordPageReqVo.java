package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 假期余额发放记录分页查询请求。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("假期余额发放记录分页查询请求")
public class HrAttBalanceRecordPageReqVo extends PageVO {

    /**
     * 员工档案ID，精确过滤；空时查询当前组织全部员工。
     */
    @ApiModelProperty("员工档案ID，精确过滤；空时查询当前组织全部员工")
    private Long employeeId;

    /**
     * 静态漏斗-假期类型ID多选
     */
    @ApiModelProperty("静态漏斗-假期类型ID多选")
    private List<Long> leaveTypeIds;

    /**
     * 静态漏斗-发放来源多选：1系统发放 2手动发放 3加班转入 4导入 5退回
     */
    @ApiModelProperty("静态漏斗-发放来源多选：1系统发放 2手动发放 3加班转入 4导入 5退回")
    private List<Integer> sources;

    /**
     * 静态漏斗-状态多选：1已撤回 2生效中
     */
    @ApiModelProperty("静态漏斗-状态多选：1已撤回 2生效中")
    private List<Integer> statuses;
}
