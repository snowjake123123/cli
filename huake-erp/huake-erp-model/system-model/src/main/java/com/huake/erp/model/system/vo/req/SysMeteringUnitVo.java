package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 计量单位Vo
 *
 * @author kimi
 * @since 2022-11-24
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysMeteringUnitVo", description = "SysMeteringUnitVo")
public class SysMeteringUnitVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6860847706327438670L;

    @ApiModelProperty("计量单位id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysMeteringUnitVo.unitId}")
    private Long unitId;

    @ApiModelProperty(value = "计量单位名称")
    @NotBlank(message = "{NotBlank.SysMeteringUnitVo.unitNameCn}")
    @Size(message = "{Size.SysMeteringUnitVo.unitNameCn}", max = 20)
    private String unitNameCn;

    @ApiModelProperty(value = "计量单位英文名称")
    @Size(message = "{Size.SysMeteringUnitVo.unitNameEn}", max = 20)
    private String unitNameEn;

    @ApiModelProperty("单位符号")
    private String unitSymbol;

//    @ApiModelProperty(value = "计量单位类别")
//    private List<Integer> unitType;

    @ApiModelProperty("计量单位名称，多选以逗号分隔")
    private List<String> unitTypeName;

    @ApiModelProperty("最小比值")
    private BigDecimal minRatio;

    @ApiModelProperty("备注")
    @Size(message = "{Size.SysMeteringUnitVo.remarks}", max = 200)
    private String remarks;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn;
}

