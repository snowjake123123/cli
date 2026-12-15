package com.huake.erp.mail.vo.app.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * app 客户归并返回数据
 *
 * @author heyangyang
 * @since 2024-01-23
 */
@Getter
@Setter
@ApiModel(value = "AccountDistributeAppRespVo", description = "移动端分发接口获取")
public class AccountDistributeAppRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7554361840666627472L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 名称
     */
    @ApiModelProperty("名称")
    private String name;

    /**
     * 客户编码
     */
    @ApiModelProperty("编码")
    private String code;

    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String mail;

    /**
     * 邮箱昵称
     */
    @ApiModelProperty("邮箱昵称")
    private String nickname;


}
