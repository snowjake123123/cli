package com.huake.erp.co.vo.resp.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 任务分类数量返回数据
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@ApiModel(value = "CoTaskCountRespVo", description = "任务分类数量返回数据")
public class CoTaskCountRespVo {

    /**
     * 全部
     */
    @ApiModelProperty("全部")
    private Long total = 0L;

    /**
     * 我负责的
     */
    @ApiModelProperty("我负责的")
    private Long mainNum = 0L;
    /**
     * 我创建的
     */
    @ApiModelProperty("我创建的")
    private Long createNum = 0L;
    /**
     * 我参与的
     */
    @ApiModelProperty("我参与的")
    private Long joinNum = 0L;

    /**
     * 抄送我的
     */
    @ApiModelProperty("抄送我的")
    private Long remindNum = 0L;

    /**
     * 待处理
     */
    @ApiModelProperty("待处理")
    private Long pendingNum = 0L;

    /**
     * 进行中
     */
    @ApiModelProperty("进行中")
    private Long doingNum = 0L;

    /**
     * 已完成
     */
    @ApiModelProperty("已完成")
    private Long finishNum = 0L;

    /**
     * 已暂停
     */
    @ApiModelProperty("已暂停")
    private Long pauseNum = 0L;


    /**
     * 已关闭
     */
    @ApiModelProperty("已关闭")
    private Long closeNum = 0L;
}
