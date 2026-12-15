package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 职级申请标准快照信息（关键维度）
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationStandardVo", description = "职级申请标准快照信息")
public class HrGradeApplicationStandardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("标准项/维度名称")
    private String name;

    @ApiModelProperty("标准描述")
    @Size(max = 1000, message = "{Size.HrGradeApplicationStandardVo.description}")
    private String description;

    @ApiModelProperty("权重")
    private Integer weight;

    @ApiModelProperty("案例说明")
    @Size(max = 500, message = "{Size.HrGradeApplicationStandardVo.caseDescription}")
    private String caseDescription;

    @ApiModelProperty("来源：1-通用标准，2-岗位标准")
    private Integer source;

    @ApiModelProperty("入围标准项/关键维度的主键ID")
    private Long itemId;

    @ApiModelProperty("通用标准/岗位标准的ID")
    private Long standardId;

    @ApiModelProperty("标准库ID")
    private Long libId;
}
