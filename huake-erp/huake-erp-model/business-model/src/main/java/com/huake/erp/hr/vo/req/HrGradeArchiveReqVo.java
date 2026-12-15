package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 职级档案请求参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeArchiveReqVo", description = "职级档案请求参数")
public class HrGradeArchiveReqVo extends PageVO {

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;

    @ApiModelProperty(value = "更新人漏斗过滤")
    private List<Long> funnelUpdateBys;

    @ApiModelProperty(value = "所属部门漏斗过滤")
    private Long deptId;

    @ApiModelProperty(value = "岗位漏斗过滤")
    private List<Long> funnelPostIds;
}
