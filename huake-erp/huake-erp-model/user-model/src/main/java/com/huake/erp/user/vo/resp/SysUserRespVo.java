package com.huake.erp.user.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.collections4.SetUtils;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.Set;

/**
 * @author kimi
 * @since 2024-08-22
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserRespVo", description = "SysUserRespVo 对象")
public class SysUserRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7134831224702818773L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("员工编号")
    private String userCode;

    @TableField(value = "real_name")
    @ApiModelProperty("用户昵称")
    private String realName;

    @TableField(value = "user_en_name")
    @ApiModelProperty("用户英文名")
    private String userEnName;

    @ApiModelProperty("工作邮箱")
    @Size(message = "{Size.SysUserRespVo.userEmail}", max = NumberConstants.ONE_HUNDRED)
    @Email(message = "{Email.SysUserRespVo.userEmail}")
    private String userEmail;

    @ApiModelProperty("贸易通账号")
    private String socialTrademanager;

    @ApiModelProperty("微信号")
    private String socialWechat;

    @ApiModelProperty("whatsapp账号")
    private String socialWhatsapp;

    @ApiModelProperty("工作电话")
    @Size(message = "{Size.SysUserRespVo.phoneNumber}", max = NumberConstants.TWENTY)
    private String phoneNumber;

    @ApiModelProperty("网络类型 0全部 1外网 2内网")
    private Integer netType;

    @ApiModelProperty("专用邮箱")
    @Size(message = "{Size.SysUserRespVo.specialEmail}", max = NumberConstants.ONE_HUNDRED)
    private String specialEmail;

    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date hireDate;

    @ApiModelProperty("在职状态")
    private Boolean jobStatus;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("分管主管id 同一个组织下 分管主管只有一个")
    private Long branchLeader;

    @ApiModelProperty("分管主管名称")
    private String branchLeaderName;

    @ApiModelProperty("直属主管id 同一个组织下 分管主管只有一个")
    private Long immediateLeader;

    @ApiModelProperty("直属主管名称")
    private String immediateLeaderName;

    @ApiModelProperty("部门信息")
    private Set<SysDept> dept = SetUtils.emptySet();

    @ApiModelProperty("角色信息")
    private Set<SysRole> role = SetUtils.emptySet();

    @ApiModelProperty("岗位信息")
    private Set<SysPost> post = SetUtils.emptySet();

    @ApiModelProperty("制单人电子签章path(打印模板使用)")
    private String electronicSignaturePath;

}
