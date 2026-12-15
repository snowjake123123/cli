package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作台 待我自评分以及待我评分数据返回
 *
 * @author heyangyang
 * @since 2024-12-21
 */
@Getter
@Setter
@ToString
@ApiModel(description = "待我自评分以及待我评分数据返回", value = "PerfWorkTodoRespVo")
public class PerfWorkTodoRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("待我自评")
    private Integer todoSelf = 0;

    @ApiModelProperty("待我评分")
    private Integer todoScore = 0;

    @ApiModelProperty("全部绩效")
    private Integer allPerf = 0;

}
