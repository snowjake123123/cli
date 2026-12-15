package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.SysPostSeq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPostSeqRespVo", description = "岗位序列响应结果")
public class SysPostSeqRespVo extends SysPostSeq {

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "父序列名称")
    private String parentName;
}
