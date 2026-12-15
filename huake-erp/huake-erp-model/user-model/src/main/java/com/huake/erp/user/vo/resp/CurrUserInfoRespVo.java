package com.huake.erp.user.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 登录后获取当前用户信息响应实体类，仅限于登录时返回用户信息使用，其余使用请自行创建对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户信息响应实体类")
public class CurrUserInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2888292816736103797L;

    @ApiModelProperty("账号ID")
    private Long accountId;

    @ApiModelProperty("登录手机号")
    private String accountPhone;

    @ApiModelProperty("登录邮箱")
    private String accountEmail;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("真实姓名")
    private String realName;

    @ApiModelProperty("身份证号")
    private String idCardNumber;

    @ApiModelProperty("用户英文名")
    private String userEnName;

    @ApiModelProperty("到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expirationTime;

    @ApiModelProperty("软件版本")
    private String pvName;

    private Long pvId;

    @ApiModelProperty("版本号")
    private String softwareVersion;

    @ApiModelProperty("头像路径")
    private String userAvatarPath;

    @ApiModelProperty("用户账号")
    private String username;

    @ApiModelProperty("密码")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @ApiModelProperty("手机号")
    private String phoneNumber;

    @ApiModelProperty("当前用户岗位信息")
    private List<CurrUserPostRespVo> postList;

    @ApiModelProperty("当前用户组织信息")
    private List<CurrUserOrgRespVo> orgList;

    @ApiModelProperty("当前用户角色信息")
    private List<CurrUserRoleRespVo> roleList;

    @ApiModelProperty("当前用户菜单信息")
    private List<CurrUserMenuRespVo> menuList;

    @ApiModelProperty("当前用户部门信息")
    private List<CurrUserDeptRespVo> deptList;

    @ApiModelProperty("是否默认密码")
    private Boolean isDefaultPwd = true;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "组织名称")
    private String orgName;

    @ApiModelProperty(value = "登录类型 web mobile")
    private String clientType;

    @ApiModelProperty(value = "是否是租户管理员")
    private Boolean tenantAdmin;

    private OriginalUserInfoRespVo originalUser;

    @ApiModelProperty(value = "系统配置小数位配置信息")
    private SysDecimalRespVo decimalConfig = new SysDecimalRespVo();

    @ApiModelProperty(value = "当前组织本位币英文简称(GGXM-2285,无参数行时为 item 默认值 CNY)")
    private String currentCurrency;

    @ApiModelProperty(value = "当前组织本位币中文名称(币别资料缺失时为空)")
    private String currencyName;

    @ApiModelProperty(value = "当前组织本位币币别资料ID(币别资料缺失时为空)")
    private Long currentCurrencyId;

}
