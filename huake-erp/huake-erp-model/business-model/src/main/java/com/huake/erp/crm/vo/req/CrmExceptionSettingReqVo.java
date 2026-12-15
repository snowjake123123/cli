package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-06-26
 */
@Getter
@Setter
@ApiModel(value = "CrmExceptionSettingReqVo", description = "客户例外设置请求参数实体类")
public class CrmExceptionSettingReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5998513920672223258L;
    /**
     * 本次操作的用户id集合
     */
    @ApiModelProperty("本次操作的用户id集合")
    @NotEmpty(message = "{NotEmpty.CrmExceptionSettingReqVo.userIds}")
    private List<Long> userIds;

    /**
     * 操作：打开：true, 关闭：false
     */
    @ApiModelProperty("操作：打开：true, 关闭：false")
    private Boolean isOpen;
}
