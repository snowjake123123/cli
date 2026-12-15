package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 用户数据批量修改
 *
 * @author heyangyang
 * @since 2024-04-11
 */
@Getter
@Setter
@ToString
public class SysUserBatchUpdateVo implements Serializable {

    @ApiModelProperty(value = "用户id集合")
    private List<Long> userIds;

    @ApiModelProperty(value = "部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty(value = "岗位id集合")
    private List<Long> postIds;

    @ApiModelProperty("分管主管id")
    private Long branchLeader;

    @ApiModelProperty("直属主管id")
    private Long immediateLeader;

    @ApiModelProperty("用户角色")
    private List<Long> roleIds;
    private Long orgId;
}
