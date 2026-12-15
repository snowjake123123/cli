package com.huake.erp.hr.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 分页返回评估人信息
 *
 * @author heyangyang
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel(description = "分页返回评估人信息", value = "PerfEvaluationExportVo")
public class PerfEvaluationExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -63328079452936794L;

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @ExcelIgnore
    private Long evaluationId;

    @ApiModelProperty(value = "序号")
    @ExcelProperty(index = 0)
    private Integer index;

    @ApiModelProperty(value = "绩效编号")
    @ExcelProperty(index = 1)
    private String evaluationCode;

    @ApiModelProperty(value = "被考核人")
    @ExcelProperty(index = 2)
    private String assessorName;

    @ApiModelProperty(value = "部门名称")
    @ExcelProperty(index = 3)
    private String deptName;

    @ApiModelProperty(value = "岗位名称")
    @ExcelProperty(index = 4)
    private String postName;

    @ApiModelProperty("考核周期")
    @ExcelProperty(index = 5)
    private String cycleTimeStr;

    @ApiModelProperty("自评得分")
    @ExcelProperty(index = 6)
    private BigDecimal selfScore;

    @ApiModelProperty("一级评分")
    @ExcelProperty(index = 7)
    private BigDecimal primaryScore;
    
    @ApiModelProperty("一级评分人")
    @ExcelProperty(index = 8)
    private String primaryScoreName;
    
    @ApiModelProperty(value = "二级评分")
    @ExcelProperty(index = 9)
    private BigDecimal secondaryScore;
    
    @ApiModelProperty(value = "二级评分人")
    @ExcelProperty(index = 10)
    private String secondaryScoreName;
    
    @ApiModelProperty(value = "增减分项")
    @ExcelProperty(index = 11)
    private String addSubtractScore;
    
    @ApiModelProperty(value = "评分人")
    @ExcelProperty(index = 12)
    private String appraiserName;
    
    @ApiModelProperty(value = "考核得分")
    @ExcelProperty(index = 14)
    private BigDecimal examineScore;

    @ApiModelProperty(value = "考核系数")
    @ExcelProperty(index = 15)
    private BigDecimal examineCoefficient;

}
