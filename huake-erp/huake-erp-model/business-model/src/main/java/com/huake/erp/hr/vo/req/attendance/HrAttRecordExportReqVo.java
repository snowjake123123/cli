package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤记录导出范围和工作表选择，沿用列表筛选，不受分页大小限制。
 *
 * @author lwk
 * @since 2026-10-18
 */
@Getter
@Setter
@ApiModel("考勤记录导出请求")
public class HrAttRecordExportReqVo extends HrAttRecordPageReqVo {
    /**
     * 勾选的日结果ID；非空时导出所选，不传、null或空集合时导出筛选及权限内全部。
     */
    @ApiModelProperty("勾选的page行id集合，不是员工或节点ID；不传、null或空集合导出筛选及权限内全部")
    private List<Long> ids;

    /**
     * 工作表：1每日统计 2请假 3外出 4出差 5加班，至少一项。
     */
    @ApiModelProperty("导出内容集合：1每日统计 2请假 3外出 4出差 5加班")
    private List<Integer> contents;
}
