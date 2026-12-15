package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-12-03
 */
@Getter
@Setter
@ApiModel("沟通-关联档案分页反参信息")
public class BpArchivesChatPageVo implements Serializable {

    @ApiModelProperty("档案id")
    private Long id;

    @ApiModelProperty("档案名称")
    private String name;

    @ApiModelProperty("档案简称")
    private String shortName;

    @ApiModelProperty("档案编码")
    private String code;

    @ApiModelProperty("档案分类名称")
    private String categoryNameStr;

    @ApiModelProperty("档案分管人名称")
    private String chargeUserNameStr;

    @ApiModelProperty("关联状态：0 主关联， 1 普通关联， 2 无关联")
    private Integer relationStatus;

}
