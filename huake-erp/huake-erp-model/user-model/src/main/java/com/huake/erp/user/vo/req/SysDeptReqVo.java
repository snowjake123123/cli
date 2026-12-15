package com.huake.erp.user.vo.req;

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
 * @author xiaokang
 * @since 2022-12-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysDeptReqVo", description = "SysDeptReqVo对象")
public class SysDeptReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 9039707540021708563L;

    /**
     * 父部门id
     */
    @ApiModelProperty("父部门id")
    private Long parentId;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("部门负责人")
    private List<Long> deptLeaders;

    @ApiModelProperty("部门负责人是否包含空")
    private Boolean deptLeadersContainsEmpty;

    @ApiModelProperty("上级部门Ids")
    private List<Long> parentDeptIds;

    @ApiModelProperty("上级部门Ids是否包含空")
    private Boolean parentDeptIdsContainsEmpty;

    /**
     * 部门状态： 0 启用 1 禁用
     */
    @ApiModelProperty("部门状态： 0 启用 1 禁用")
    private List<Integer> deptStatusList;

}
