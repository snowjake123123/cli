package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_invite_link")
@ApiModel(value = "SysInviteLink", description = "邀请链接表实体")
public class SysInviteLink extends BaseModel {

    @ApiModelProperty(value = "主键id", required = true)
    private Long id;

    @ApiModelProperty(value = "类型:1-二维码 2-链接")
    private Integer type;

    @ApiModelProperty(value = "链接地址")
    private String link;

    @ApiModelProperty(value = "到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expirationTime;

    @ApiModelProperty(value = "是否有效0:无效 1:有效")
    private Boolean valid;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "创建人是否租户管理员")
    private Boolean isTenantAdmin;
}
    