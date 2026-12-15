package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeChannelReqVo", description = "职级通道请求参数")
public class HrGradeChannelReqVo extends PageVO {

    @ApiModelProperty(value = "父通道id")
    private Long parentId;

    @ApiModelProperty(value = "状态")
    private List<Integer> enables;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;
}
