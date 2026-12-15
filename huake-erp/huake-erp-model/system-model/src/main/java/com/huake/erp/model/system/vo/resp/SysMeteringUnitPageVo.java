package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 计量单位信息表(SysMeteringUnit)实体类
 *
 * @author kimi
 * @since 2022-11-22
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysMeteringUnitPageVo", description = "SysMeteringUnitPageVo对象")
public class SysMeteringUnitPageVo extends BaseVo {
    @Serial
    private static final long serialVersionUID = -3394756994796081098L;

    @ApiModelProperty(value = "计量单位id")
    private Long unitId;

    @ApiModelProperty(value = "计量单位名称")
    private String unitNameCn;

    @ApiModelProperty(value = "计量单位英文名称")
    private String unitNameEn;

    @ApiModelProperty("单位符号")
    private String unitSymbol;

    @ApiModelProperty("最小比值")
    private BigDecimal minRatio;

    @ApiModelProperty(value = "计量单位状态")
    private Integer unitStatus;
    private Integer sort;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "计量单位类别名称")
    private String unitTypeName;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn;
}

