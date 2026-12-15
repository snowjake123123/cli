package com.huake.erp.form.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
/**
 * 自定义表单分类分页查询请求参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysCustomFormCatalogPageReqVo", description = "表单分类分页查询入参")
public class SysCustomFormCatalogPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类类型 (1:系统内置 0:用户创建)，不传则查询全部")
    private Integer isSys;
}
