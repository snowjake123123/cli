package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


/**
 * 用户账号签章vo
 *
 * @author xiaokang
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserElectronicSignVo", description = "SysUserElectronicSignVo 对象")
public class SysUserElectronicSignVo {

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户昵称")
    private String realName;

    @ApiModelProperty("租户id")
    private Long accountId;

    @ApiModelProperty("电子签章id")
    private Long electronicSignature;

    @ApiModelProperty("电子签章地址")
    private String electronicSignaturePath;

}
