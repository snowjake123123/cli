package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;


@Setter
@Getter
@ToString
@ApiModel(value = "SysUserAccountUpsertVo", description = "新增|编辑账号用户Vo对象")
public class SysUserAccountUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6869199127752358732L;

    @ApiModelProperty("用户信息")
    @Valid
    private SysUserUpsertVo user;

    @ApiModelProperty("账号信息")
//    @NotNull(message = "账号信息不能为空")
//    @Valid
    private SysAccountUpsertVo account;

    @ApiModelProperty("文件信息")
    private List<BizFileReqVo> fileReq;
}
