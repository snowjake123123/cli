package com.huake.erp.hr.vo.resp;

import com.huake.erp.model.base.model.node.BaseNode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 岗位序列树节点
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@ApiModel("岗位序列树节点")
public class SysPostSeqTreeNode extends BaseNode {

    @ApiModelProperty("序列编码")
    private String seqCode;

    @ApiModelProperty("序列名称")
    private String seqName;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @ApiModelProperty("排序值")
    private Integer sortOrder;
}
