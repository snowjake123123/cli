package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 组织数据
 *
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysOrgTreeVo", description = "SysOrgTreeVo对象")
public class SysOrgTreeVo {

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("节点数据")
    private List<OrgTreeNode> nodes;


}
