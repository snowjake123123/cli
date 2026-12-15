package com.huake.erp.hr.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 得分成绩
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "得分成绩", value = "PerfEvaluatorObviousRespVo")
public class PerfEvaluatorObviousRespVo extends PerfEvaluatorObvious {

    @Serial
    private static final long serialVersionUID = 3822057409560072378L;

    /**
     * 等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价
     */
    @ApiModelProperty(value = "等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价 4 申诉评分 5 特权用户评分")
    @TableField("level")
    private Integer level;

    @ApiModelProperty("是否显示分数")
    private Boolean showScore = Boolean.FALSE;

    @ApiModelProperty("评分说明")
    private String remark;
}
