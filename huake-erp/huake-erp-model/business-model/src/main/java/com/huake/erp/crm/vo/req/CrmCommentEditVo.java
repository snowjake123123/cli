package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 修改客户相关点评信息视图对象
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmCommentEditVo")
public class CrmCommentEditVo {

    /**
     * 点评内容
     */
    @ApiModelProperty("点评内容")
    private String commentContent;

}
