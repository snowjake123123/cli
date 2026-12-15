package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPostSeqReqVo", description = "岗位序列请求参数")
public class SysPostSeqReqVo extends PageVO {

    @ApiModelProperty(value = "序列名称")
    private String seqName;

    @ApiModelProperty(value = "状态")
    private List<Integer> enables;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;

    @ApiModelProperty(value = "父节点ID（用于递归查询）")
    private Long parentId;
}
