package com.huake.erp.hr.vo.req;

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
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 职级保存 VO
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeLevelSaveVo", description = "职级保存参数")
public class HrGradeLevelSaveVo implements EditBase, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @HrModuleId
    @ApiModelProperty("主键ID")
    private Long id;

    @HrModuleCode
    @ApiModelProperty("职级编号")
    @Size(max = 64, message = "{Size.HrGradeLevelSaveVo.levelCode}", groups = UpdateGroup.class)
    private String levelCode;

    @HrModuleName
    @NotBlank(message = "{NotBlank.HrGradeLevelSaveVo.levelName}")
    @Size(max = 20, message = "{Size.HrGradeLevelSaveVo.levelName}")
    @FieldName(value = "职级名称", plateName = PlateNameEnum.BASE)
    @ApiModelProperty("职级名称")
    private String levelName;

    @ApiModelProperty("职级代码")
    private String levelMark;

    @ApiModelProperty("职级数字")
    @Range(max = 100, message = "{Size.HrGradeLevelSaveVo.markNum}")
    private Integer markNum;

    @ApiModelProperty("职级完整代码")
    @FieldName(value = "职级代码", plateName = PlateNameEnum.BASE)
    private String levelFullMark;

    @NotNull(message = "{NotNull.HrGradeLevelSaveVo.channelId}")
    @ApiModelProperty("所属职级通道ID")
    private Long channelId;

    @ApiModelProperty("职级层级")
    private Integer levelRank;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

    @ApiModelProperty("适用岗位ID列表")
    private List<Long> postIds;

    @Override
    public Long getMId() {
        return id;
    }
}
