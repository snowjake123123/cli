package com.huake.erp.hr.vo.resp;

import com.huake.erp.model.base.model.node.BaseNode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 职级通道树节点
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@ApiModel("职级通道树节点")
public class HrGradeChannelTreeNode extends BaseNode {

    @ApiModelProperty("通道编号")
    private String channelCode;

    @ApiModelProperty("通道名称")
    private String channelName;

    @ApiModelProperty("通道代码")
    private String channelMark;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @ApiModelProperty("排序值")
    private Integer sortOrder;
}
