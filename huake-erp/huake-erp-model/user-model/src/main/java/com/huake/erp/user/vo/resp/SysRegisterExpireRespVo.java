package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 注册过期校验返回对象
 *
 * @author lwk
 * @date 2025/08/22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRegisterExpireRespVo", description = "SysRegisterExpireRespVo对象")
public class SysRegisterExpireRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5264761279636401586L;

    @ApiModelProperty(value = "是否有效true有效，false过期")
    private Boolean valid;

    @ApiModelProperty(value = "邀请组织")
    private String orgName;
}
