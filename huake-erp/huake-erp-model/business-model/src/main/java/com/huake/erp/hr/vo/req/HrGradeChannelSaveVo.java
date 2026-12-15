package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.annotation.HrModuleCode;
import com.huake.erp.user.annotation.HrModuleId;
import com.huake.erp.user.annotation.HrModuleName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 职级通道保存 VO
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeChannelSaveVo", description = "职级通道保存参数")
public class HrGradeChannelSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @HrModuleId
    @ApiModelProperty("主键ID")
    private Long id;

    @HrModuleCode
    @ApiModelProperty("通道编号")
    @Size(max = 64, message = "{Size.HrGradeChannelSaveVo.channelCode}", groups = UpdateGroup.class)
    private String channelCode;

    @HrModuleName
    @NotBlank(message = "{NotBlank.HrGradeChannelSaveVo.channelName}")
    @Size(max = 20, message = "{Size.HrGradeChannelSaveVo.channelName}")
    @ApiModelProperty("通道名称")
    private String channelName;

    @NotBlank(message = "{NotBlank.HrGradeChannelSaveVo.channelMark}")
    @Size(max = 5, message = "{Size.HrGradeChannelSaveVo.channelMark}")
    @ApiModelProperty("通道代码")
    private String channelMark;

    @ApiModelProperty("通道类别 1-专业类2-管理类3-技术类4-合伙类")
    private Integer channelCategory;

    @ApiModelProperty("上级通道ID，0表示顶级")
    private Long parentId;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @ApiModelProperty("所属组织ID")
    private Long orgId;
}
