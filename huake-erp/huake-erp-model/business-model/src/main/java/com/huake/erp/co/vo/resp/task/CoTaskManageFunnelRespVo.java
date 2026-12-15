package com.huake.erp.co.vo.resp.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 任务管理漏斗内容返回数据
 *
 * @author zhangfan
 * @since 2024-04-01
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskManageFunnelRespVo", description = "任务管理漏斗内容返回数据")
public class CoTaskManageFunnelRespVo implements Serializable {
    /**
     * 负责人漏斗信息
     */
    @ApiModelProperty("负责人漏斗信息")
    private List<String> mainFunnel;

    /**
     * 参与人漏斗信息
     */
    @ApiModelProperty("参与人漏斗信息")
    private List<String> joinFunnel;

    /**
     * 抄送人漏斗信息
     */
    @ApiModelProperty("抄送人漏斗信息")
    private List<String> remindFunnel;

    /**
     * 任务类别漏斗信息
     */
    @ApiModelProperty("标签漏斗信息")
    private List<String> tagFunnel;

}
