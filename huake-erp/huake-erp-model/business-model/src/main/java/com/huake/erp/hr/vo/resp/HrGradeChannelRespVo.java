package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeChannel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeChannelRespVo", description = "职级通道响应结果")
public class HrGradeChannelRespVo extends HrGradeChannel {

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "父通道名称")
    private String parentName;
}
