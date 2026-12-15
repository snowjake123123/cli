package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 编码规则新增/修改实体类
 *
 * @author jiangzc
 * @since 2022-11-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCodeRuleAddVo")
public class SysCodeRuleAddVo {

    /**
     * 编码名称
     */
    @ApiModelProperty("单据名称")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysCodeRuleAddVo.billId}")
    private Long billId;

    /**
     * 模板id
     */
    @ApiModelProperty("模板id")
    @NotNull(message = "{NotNull.SysCodeRuleAddVo.moduleId}")
    private Long moduleId;

    /**
     * 系统单据ID
     */
    @ApiModelProperty("系统单据ID")
    @NotNull(message = "{NotNull.SysCodeRuleAddVo.sysBillId}")
    private Long sysBillId;

    /**
     * 单据名称
     */
    @ApiModelProperty("单据名称")
    @NotBlank(message = "{NotBlank.SysCodeRuleAddVo.billName}")
    private String billName;

    /**
     * 唯一标识
     */
    @ApiModelProperty("唯一标识")
    private String billKey;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    /**
     * 编码规则预览值
     */
    @ApiModelProperty("编码规则预览值")
    @NotBlank(message = "{NotBlank.SysCodeRuleAddVo.codePreview}")
    private String codePreview;

    @ApiModelProperty("编码分段")
    @NotEmpty(message = "{NotEmpty.SysCodeRuleAddVo.segmentList}")
    private List<SysCodeRuleSegment> segmentList;

}
