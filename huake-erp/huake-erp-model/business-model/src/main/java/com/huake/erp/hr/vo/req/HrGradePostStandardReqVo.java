package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 岗位职级标准请求参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradePostStandardReqVo", description = "岗位职级标准请求参数")
public class HrGradePostStandardReqVo extends PageVO {

    @ApiModelProperty(value = "岗位名称")
    private String postName;

    @ApiModelProperty(value = "所属部门")
    private Long deptId;

    @ApiModelProperty(value = "岗位序列ID")
    private Long postSeqId;

    @ApiModelProperty(value = "职级代码")
    private String levelCode;

    @ApiModelProperty(value = "状态：-1-未发布，0-已发布，1-已失效")
    private List<Integer> statuses;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;

    @ApiModelProperty(value = "更新人漏斗过滤")
    private List<Long> funnelUpdateBys;

    @ApiModelProperty(value = "职级代码漏斗过滤")
    private List<Long> funnelLevelCodes;

    @ApiModelProperty(value = "版本号漏斗过滤")
    private List<String> funnelVersionCodes;

    @ApiModelProperty(value = "权限范围内的岗位", hidden = true)
    private List<Long> visiblePostIds;

    @ApiModelProperty("主键ID列表")
    private List<Long> ids;
}
