package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysOrganization;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 组织详情vo
 *
 * @author kimi
 * @since 2023-03-23
 **/
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysOrganizationVo", description = "SysOrganizationVo 对象")
public class SysOrganizationVo extends SysOrganization {

    @Serial
    private static final long serialVersionUID = -6817831696345483821L;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("负责人名称")
    private String masterPersonName;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty("管理员账号id")
    private Long adminId;

    @ApiModelProperty("管理员账号")
    private String adminAccount;
    /**
     * 公章地址
     */
    @ApiModelProperty("公章")
    private String officialSealPath;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    private String contractualOfficialSealPath;

    @ApiModelProperty("公章")
    private Long officialSeal;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    private Long contractualOfficialSeal;

    /**
     * logo
     */
    @ApiModelProperty("logo")
    private String logoPath;

    @ApiModelProperty("headerLogo")
    private String headerLogoPath;

    @ApiModelProperty("登录页背景图地址")
    private String loginBackgroundPath;

    @ApiModelProperty("登录页背景图名称")
    private String loginBackgroundName;

    @ApiModelProperty("登录页背景图格式")
    private String loginBackgroundExt;

    @ApiModelProperty("附件信息")
    private List<BizFileRespVo> fileResp;

    @ApiModelProperty("自定义章一路径")
    private String customSeal1Path;
    
    @ApiModelProperty("自定义章二路径")
    private String customSeal2Path;
    
    @ApiModelProperty("自定义章三路径")
    private String customSeal3Path;
}
