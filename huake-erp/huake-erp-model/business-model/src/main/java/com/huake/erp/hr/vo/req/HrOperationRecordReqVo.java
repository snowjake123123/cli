package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * HR操作记录分页查询请求参数
 *
 * @author lwk
 * @date 2026-06-05
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrOperationRecordReqVo", description = "HR操作记录分页查询请求参数")
public class HrOperationRecordReqVo extends PageVO {

    @ApiModelProperty(value = "业务类型")
    private String moduleType;

    @ApiModelProperty(value = "业务数据ID（选中某条数据时传入，查该数据的操作记录；不传则查所有）")
    private List<Long> moduleIds;

    @ApiModelProperty(value = "操作类型漏斗过滤（新增/修改/删除）")
    private List<Integer> funnelTypes;
}
