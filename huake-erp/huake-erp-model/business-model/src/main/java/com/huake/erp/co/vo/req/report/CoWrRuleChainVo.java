package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-规则汇报链明细参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleChainVo", description = "工作报告中心-规则汇报链明细参数")
public class CoWrRuleChainVo implements Serializable {

    @ApiModelProperty("顺序号")
    private Integer seq;

    @ApiModelProperty("接收方式 1一级主管 2二级主管 3N级主管 4指定岗位 5指定人员")
    private Integer receiveType;

    @ApiModelProperty("N级主管层级 1~10（仅 receiveType=3）")
    private Integer levelN;

    @ApiModelProperty("接收对象ID（指定岗位/指定人员）")
    private Long targetId;

    @ApiModelProperty("接收对象名称")
    private String targetName;

    @ApiModelProperty("是否负责审阅 0否 1是")
    private Boolean reviewFlag;

    @ApiModelProperty("解析后的接收人姓名集合（命中规则查询时返回）")
    private List<String> receiverNames;
}
