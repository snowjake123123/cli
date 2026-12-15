package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-规则抄送人明细
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_rule_cc")
@ApiModel(value = "CoWrRuleCc对象", description = "工作报告中心-规则抄送人明细")
@Setter
@Getter
public class CoWrRuleCc extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 抄送ID
     */
    @TableId(value = "cc_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("抄送ID")
    private Long ccId;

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
     * 抄送人ID
     */
    @ApiModelProperty("抄送人ID")
    private Long targetId;

    /**
     * 抄送人姓名
     */
    @ApiModelProperty("抄送人姓名")
    private String targetName;
}
