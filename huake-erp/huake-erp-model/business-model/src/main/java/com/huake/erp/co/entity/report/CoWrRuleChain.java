package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-规则汇报链明细
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_rule_chain")
@ApiModel(value = "CoWrRuleChain对象", description = "工作报告中心-规则汇报链明细")
@Setter
@Getter
public class CoWrRuleChain extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 汇报链ID
     */
    @TableId(value = "chain_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("汇报链ID")
    private Long chainId;

    /**
     * 规则ID
     */
    @ApiModelProperty("规则ID")
    private Long ruleId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 顺序号
     */
    @ApiModelProperty("顺序号")
    private Integer seq;

    /**
     * 接收方式：1一级主管 2二级主管 3N级主管 4指定岗位 5指定人员
     */
    @ApiModelProperty("接收方式 1一级主管 2二级主管 3N级主管 4指定岗位 5指定人员")
    private Integer receiveType;

    /**
     * N级主管层级：1~10（仅 receive_type=3）
     */
    @ApiModelProperty("N级主管层级 1~10")
    private Integer levelN;

    /**
     * 接收对象ID（指定岗位/指定人员）
     */
    @ApiModelProperty("接收对象ID")
    private Long targetId;

    /**
     * 接收对象名称
     */
    @ApiModelProperty("接收对象名称")
    private String targetName;

    /**
     * 是否负责审阅：0否 1是
     */
    @TableField("review_flag")
    @ApiModelProperty("是否负责审阅 0否 1是")
    private Boolean reviewFlag;
}
