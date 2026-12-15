package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.edm.enums.EdmTemplateTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * edm模板搜索vo
 *
 * @author xiaokang
 * @since 2024-07-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmMailTemplateSearchVo", description = "EdmMailTemplateSearchVo 对象")
public class EdmMailTemplateSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2493125384521861097L;

    /**
     * @see EdmTemplateTypeEnum
     */
    @ApiModelProperty("模板类型 0-公共模板 1-个人模板 2-推荐模板")
    @NotNull(message = "{NotNull.EdmMailTemplateSearchVo.templateType}")
    private Integer templateType;

    @ApiModelProperty("用户id")
    private Long userId;


}
