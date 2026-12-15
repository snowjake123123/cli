package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 岗位批量修改入参 VO
 *
 * @author lwk
 * @since 2026-06-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysPostModifyFieldVo", description = "岗位批量修改参数")
public class SysPostModifyFieldVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "编辑批次ID不能为空")
    @ApiModelProperty("批量修改唯一批次ID")
    private String editId;

    @ApiModelProperty("修改类型 1-修改勾选，2-修改全部")
    private Integer editType;

    @ApiModelProperty("岗位序列ID")
    private Long postSeqId;

    @ApiModelProperty("所属部门IDs")
    private List<Long> deptIds;

    @ApiModelProperty("上级岗位ID")
    private Long parentId;

    @ApiModelProperty("职级起始ID")
    private Long levelRangeStartId;

    @ApiModelProperty("职级范围起")
    private String levelRangeStart;

    @ApiModelProperty("职级结束ID")
    private Long levelRangeEndId;

    @ApiModelProperty("职级范围止")
    private String levelRangeEnd;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer postStatus;
}
