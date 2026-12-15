package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 编码规则分页列表查询入参
 *
 * @author jiangzc
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CodeRuleQueryVo", description = "编码规则分页列表查询入参")
public class SysCodeRuleQueryVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 8441127349377305792L;
    /**
     * 模板Id
     */
    @NotNull(message = "{NotNull.SysCodeRuleQueryVo.moduleId}")
    @ApiModelProperty("模板Id")
    private Long moduleId;
    /**
     * 单据类型ids
     */
    @ApiModelProperty("单据类型ids")
    private List<Long> sysBillIds;
    /**
     * 不包含的单据ids
     */
    @ApiModelProperty("不包含的单据ids")
    private List<Long> nonBillIds;

    /**
     * 0:启用，1禁用
     */
    @ApiModelProperty(value = "0:启用，1禁用")
    private List<Integer> isEnabledList;
    
    @ApiModelProperty(value = "是否内置")
    private Boolean isBuildIn;

    /**
     * 编码唯一key
     */
    @ApiModelProperty("编码唯一key")
    private String codeUniqueKey;

    @ApiModelProperty("租户id")
    private Long tenantId;
    private Long pvId;

}
