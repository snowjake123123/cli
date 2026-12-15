package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysUserReqVo", description = "SysUserReqVo对象")
public class SysUserReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -488890519263246514L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("角色id")
    private Long roleId;

    @ApiModelProperty("左侧树结构所选部门id")
    private Long deptId;

    @ApiModelProperty("部门id集合，漏斗筛选多部门用户")
    private List<Long> deptIds;

    @ApiModelProperty("部门id集合，漏斗筛选多部门用户")
    private List<Long> nonZeroDeptIds;

    @ApiModelProperty("部门id集合，漏斗筛选多部门用户")
    private Boolean deptHasZero;

    @ApiModelProperty("角色id集合，用于筛选多角色用户")
    private List<Long> roleIds;

    @ApiModelProperty(value = "角色id集合是否包含空", hidden = true)
    private Boolean roleIdsContainsEmpty;

    @ApiModelProperty("帐号状态0:正常，1：禁用")
    private Integer userStatus;

    @ApiModelProperty("角色管理处查询 赋值为1")
    private Integer roleRequires = 0;

    @ApiModelProperty("是否不包含当前操作用户")
    private Boolean notIncludeCurrentUser;

    @ApiModelProperty("直属主管id集合")
    private List<Long> immediateLeaderList;

    @ApiModelProperty(value = "直属主管id集合是否包含空", hidden = true)
    private Boolean immediateLeaderContainsEmpty;

    @ApiModelProperty("分属主管id集合")
    private List<Long> branchLeaderList;

    @ApiModelProperty(value = "分属主管id集合是否包含空", hidden = true)
    private Boolean branchLeaderContainsEmpty;

    @ApiModelProperty("用户id集合")
    private Collection<Long> userIdList;

    @ApiModelProperty("用户state集合")
    private Collection<Integer> userStateList;

    /**
     * true-当前，false-全部
     */
//    @ApiModelProperty("分类筛选icon")
//    private Boolean onlyMySelf;

    @ApiModelProperty("是否全部")
    private Boolean isAllCategory;


    // 调整：支持岗位名称多选（漏斗筛选条件）
    @ApiModelProperty("岗位ID集合")
    private List<Long> postIds;

    @ApiModelProperty(value = "岗位ID集合是否包含空", hidden = true)
    private Boolean postIdsContainsEmpty;

    @ApiModelProperty(value = "是否启用参与人搜索模式（keyword只搜索用户编号、员工编号、姓名、参与人）")
    private Boolean enableParticipantSearch;

    /**
     * 排除的用户ID
     */
    @JsonIgnore
    private List<Long> excludeUserIdList;

}
