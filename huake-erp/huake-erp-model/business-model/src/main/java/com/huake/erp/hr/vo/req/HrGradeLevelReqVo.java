package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 职级分页查询请求参数
 *
 * @author lwk
 * @date 2026/06/02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeLevelReqVo", description = "职级分页查询请求参数")
public class HrGradeLevelReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("查询类型：1-按通道查询，2-按部门查询")
    private Integer selectType;

    @ApiModelProperty("所属职级通道ID")
    private Long channelId;

    @ApiModelProperty("所属部门ID(用于切换按部门查询)")
    private Long deptId;

    @ApiModelProperty("职级层级")
    private List<Integer> levelRanks;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private List<Integer> enables;

    @ApiModelProperty("创建人")
    private List<Long> createBys;

    @ApiModelProperty("更新人")
    private List<Long> updateBys;

    @ApiModelProperty("职级ID集合")
    private List<Long> levelIds;

    @ApiModelProperty("修改类型 1-修改勾选，2-修改全部")
    private Integer editType;

    @ApiModelProperty("批量修改唯一批次ID")
    private String editId;

    @ApiModelProperty("选择的职级id集合")
    private List<Long> ids;
}
