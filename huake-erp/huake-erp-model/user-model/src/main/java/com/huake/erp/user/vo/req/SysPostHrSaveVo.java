package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.annotation.HrModuleCode;
import com.huake.erp.user.annotation.HrModuleId;
import com.huake.erp.user.annotation.HrModuleName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 岗位保存VO(HR专用)
 *
 * @author lwk
 * @since 2026-06-09
 */
@Getter
@Setter
@ApiModel(value = "SysPostHrSaveVo", description = "岗位保存VO(HR专用)")
public class SysPostHrSaveVo implements EditBase, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 切面通过此字段获取 moduleId
     */
    @HrModuleId
    @ApiModelProperty(value = "岗位id", notes = "编辑时必传")
    @NotNull(groups = {UpdateGroup.class}, message = "岗位id不能为空")
    private Long postId;

    /**
     * 切面通过此字段获取 moduleCode
     */
    @HrModuleCode
    @ApiModelProperty("岗位编码")
    @Size(max = 64, message = "{Size.SysPostHrSaveVo.postCode}", groups = UpdateGroup.class)
    private String postCode;

    @ApiModelProperty("父节点ID")
    private Long parentId;

    @HrModuleName
    @ApiModelProperty("岗位中文名称")
    @NotBlank(message = "{NotBlank.SysPostHrSaveVo.postName}")
    @Size(max = 25, message = "{Size.SysPostHrSaveVo.postName}")
    @FieldName(value = "岗位名称", plateName = PlateNameEnum.BASE)
    private String postName;

    @ApiModelProperty("岗位英文名称")
    @Size(max = 25, message = "{Size.SysPostHrSaveVo.postName}")
    private String postEnName;

    @ApiModelProperty("岗位对外名称")
    @FieldName(value = "对外名称", plateName = PlateNameEnum.BASE)
    @Size(max = 20, message = "{Size.SysPostHrSaveVo.postOuterName}")
    private String postOuterName;

    @ApiModelProperty("岗位别名,多个以逗号分隔")
    @FieldName(value = "岗位别名", plateName = PlateNameEnum.BASE)
    private String postAlias;

    @ApiModelProperty("岗位状态：0：启用，1：未启用|禁用")
    @NotNull(message = "岗位状态不能为空")
    private Integer postStatus;

    @ApiModelProperty("岗位序列ID")
    private Long postSeqId;

    @ApiModelProperty("职级起始ID")
    private Long levelRangeStartId;

    @ApiModelProperty("职级起始名称")
    private String levelRangeStart;

    @ApiModelProperty("职级结束ID")
    private Long levelRangeEndId;

    @ApiModelProperty("职级结束名称")
    private String levelRangeEnd;

    @ApiModelProperty("部门ids")
    @NotEmpty(message = "部门不能为空")
    private List<Long> deptIds;

    @ApiModelProperty(hidden = true)
    @FieldName(value = "上级岗位", plateName = PlateNameEnum.BASE)
    private String parentPostName;

    @ApiModelProperty(hidden = true)
    @FieldName(value = "所属部门", plateName = PlateNameEnum.BASE)
    private String deptNames;

    @ApiModelProperty(hidden = true)
    @FieldName(value = "岗位状态", plateName = PlateNameEnum.BASE)
    private String postStatusName;

    @ApiModelProperty(hidden = true)
    @FieldName(value = "岗位序列", plateName = PlateNameEnum.BASE)
    private String postSeqName;

    @Override
    public Long getMId() {
        return postId;
    }
}
