package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈任务操作记录分页请求（R-08；可见性条件 userId/userIdsPermission/allDataPermission 由 Service 组装）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkOperateRecordPageReqVo", description = "面谈任务操作记录分页请求")
public class HrTalkOperateRecordPageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 操作类型筛选: 1 新增 2 修改 3 删除 */
    @ApiModelProperty("操作类型筛选: 1 新增 2 修改 3 删除")
    private List<Integer> operateTypes;

    /** 勾选面谈的任务id集合（列表勾选后只查勾选任务；空=查全部可见记录） */
    @ApiModelProperty("勾选面谈的任务id集合（列表勾选后只查勾选任务；空=查全部可见记录）")
    private List<Long> talkIds;

    /**
     * 系统操作人展示名，由 Service 按当前语言覆盖，不接受前端指定。
     */
    @ApiModelProperty(value = "系统操作人展示名（Service填充，非前端传参）", hidden = true)
    private String systemOperatorName;

    /** 全量数据例外(Service按数据权限范围含最大权限标识0填充,非前端传参) */
    @ApiModelProperty("全量数据例外(Service按数据权限范围含最大权限标识0填充,非前端传参)")
    private Boolean allDataPermission;
}
