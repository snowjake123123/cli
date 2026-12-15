package com.huake.erp.user.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserOrgDetailVo", description = "SysUserOrgDetailVo 对象")
public class SysUserOrgDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7134831224702818773L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("分管主管id 同一个组织下 分管主管只有一个")
    private Long branchLeader;

    @ApiModelProperty("分管主管名称")
    private String branchLeaderName;

    @ApiModelProperty("直属主管id 同一个组织下 分管主管只有一个")
    private Long immediateLeader;

    @ApiModelProperty("直属主管名称")
    private String immediateLeaderName;

    @ApiModelProperty("部门信息")
    private List<SysDept> dept = Lists.newArrayList();

    @ApiModelProperty("角色信息")
    private List<SysRole> role = Lists.newArrayList();

    @ApiModelProperty("岗位信息")
    private List<SysPost> post = Lists.newArrayList();

}
