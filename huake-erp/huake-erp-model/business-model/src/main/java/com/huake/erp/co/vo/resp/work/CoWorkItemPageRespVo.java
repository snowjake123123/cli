package com.huake.erp.co.vo.resp.work;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作项查询返回数据
 *
 * @author zhangfan
 * @since 2024-05-17
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWorkItemPageRespVo", description = "工作项查询返回数据")
public class CoWorkItemPageRespVo implements Serializable {

    /**
     * 主题
     */
    @ApiModelProperty("主题")
    private String theme;

    /**
     * 状态
     */
    @ApiModelProperty("状态")
    private Integer state;

    /**
     * 状态名称
     */
    @ApiModelProperty("状态名称")
    private String stateStr;

    /**
     * 实际工时
     */
    @ApiModelProperty("实际工时")
    private Double actualWorkHourTotal;

}
