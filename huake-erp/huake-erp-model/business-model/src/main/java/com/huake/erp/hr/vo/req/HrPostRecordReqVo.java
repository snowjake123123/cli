package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 岗位操作记录分页查询请求参数
 *
 * @author lwk
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrPostRecordReqVo", description = "岗位操作记录分页查询参数")
public class HrPostRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("岗位序列ID")
    private Long postSeqId;

    @ApiModelProperty(value = "业务数据ID（选中某条数据时传入，查该数据的操作记录；不传则查所有）")
    private List<Long> moduleIds;

    @ApiModelProperty(value = "操作类型漏斗过滤（新增/修改/删除）")
    private List<Integer> operateTypes;

    @ApiModelProperty("部门id")
    private Long deptId;
}
