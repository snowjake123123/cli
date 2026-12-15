package com.huake.erp.co.vo.resp.plan;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 计划分类数量返回数据
 *
 * @author lw
 * @date 2024/06/24
 */
@Setter
@Getter
@ApiModel(value = "CoPlanCountRespVo", description = "计划分类数量返回数据")
public class CoPlanCountRespVo {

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
     * 未开始
     */
    @ApiModelProperty("未开始")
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
     * 已取消
     */
    @ApiModelProperty("已取消")
    private Long closeNum = 0L;
}
