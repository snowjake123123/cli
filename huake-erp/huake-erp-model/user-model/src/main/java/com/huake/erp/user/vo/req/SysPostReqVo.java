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
@ApiModel(value = "SysPostReqVo", description = "SysPostReqVo 对象")
public class SysPostReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -1247514337134451174L;

    @ApiModelProperty("父节点id")
    private Long postId;

    @ApiModelProperty("部门ids")
    private List<Long> deptIds;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("岗位状态：0：启用，1：未启用|禁用")
    private Integer postStatus;

    @ApiModelProperty("岗位状态集合")
    private List<Integer> postStateList;

    @ApiModelProperty("岗位序列ID")
    private Long postSeqId;

    @ApiModelProperty("HR专属的部门过滤ID")
    private Long hrDeptId;

    @ApiModelProperty("岗位对外名称(或者别名)")
    private String postOuterName;

    @ApiModelProperty("岗位别名,多个以逗号分隔")
    private String postAlias;

    @ApiModelProperty("漏斗-部门过滤列表")
    private List<Long> funnelDeptIds;

    @ApiModelProperty("漏斗-上级岗位过滤列表")
    private List<Long> funnelParentPostIds;

    @ApiModelProperty("漏斗-创建人过滤列表")
    private List<Long> funnelCreateBys;

    @ApiModelProperty("漏斗-关键字")
    private String funnelKeyword;

    @ApiModelProperty("漏斗-排序")
    private List<String> funnelSorts;

    @ApiModelProperty("岗位ID集合")
    private List<Long> postIds;

    @ApiModelProperty("修改类型 1-修改勾选，2-修改全部")
    private Integer editType;

    @ApiModelProperty("批量修改唯一批次ID")
    private String editId;
}

