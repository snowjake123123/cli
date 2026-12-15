package com.huake.erp.form.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
/**
 * 自定义表单列表分页查询与筛选参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysCustomFormPageReqVo", description = "表单分页查询入参")
public class SysCustomFormPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单分类ID")
    private Long catalogId;

    @ApiModelProperty("表单来源列表")
    private List<Integer> formSourceList;

    @ApiModelProperty("表单状态列表")
    private List<Integer> formStatusList;

    @ApiModelProperty("创建人id集合")
    private List<Long> createByList;
}
