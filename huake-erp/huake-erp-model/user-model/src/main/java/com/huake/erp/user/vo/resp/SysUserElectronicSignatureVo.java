package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户签名信息返回
 *
 * @author heyangyang
 * @since 2024-10-18
 */
@Getter
@Setter
@ToString
public class SysUserElectronicSignatureVo {

    @ApiModelProperty("账户id")
    private Long accountId;

    @ApiModelProperty("用户签名id")
    private String electronicSignature;

}
