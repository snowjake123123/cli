package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企微客户档案关联操作确认提示。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationPromptRespVo {

    @ApiModelProperty("弹窗标题")
    private String title;

    @ApiModelProperty("操作类型")
    private String actionType;

    @ApiModelProperty("确认提示文案")
    private String promptMessage;

    @ApiModelProperty("取消按钮文案")
    private String cancelButtonText;

    @ApiModelProperty("确认按钮文案")
    private String confirmButtonText;

    @ApiModelProperty("是否需要前端弹出确认框")
    private Boolean needConfirm;
}
