package com.huake.erp.co.vo.resp.plan;

import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 计划管理漏斗内容返回数据
 *
 * @author zhangfan
 * @since 2024-04-01
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPlanManageFunnelRespVo", description = "计划管理漏斗内容返回数据")
public class CoPlanManageFunnelRespVo implements Serializable {

    /**
     * 负责人漏斗信息
     */
    @ApiModelProperty("负责人漏斗信息")
    private List<DownListVo> mainFunnel;

    /**
     * 参与人漏斗信息
     */
    @ApiModelProperty("参与人漏斗信息")
    private List<DownListVo> joinFunnel;

    /**
     * 抄送人漏斗信息
     */
    @ApiModelProperty("抄送人漏斗信息")
    private List<DownListVo> remindFunnel;

    /**
     * 创建人漏斗信息
     */
    @ApiModelProperty("创建人漏斗信息")
    private List<DownListVo> createByFunnel;
}
