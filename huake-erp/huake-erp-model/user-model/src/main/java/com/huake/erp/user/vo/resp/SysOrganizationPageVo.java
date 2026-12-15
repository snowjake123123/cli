package com.huake.erp.user.vo.resp;

import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 组织分页列表vo
 *
 * @author kimi
 * @since 2023-03-23
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "SysOrganizationPageVo", description = "SysOrganizationPageVo 对象")
public class SysOrganizationPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6817831696345483821L;

    @ApiModelProperty("组织id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysOrganizationPageVo.orgId}")
    @TableId
    private Long orgId;
    /**
     * 组织名称
     */
    @ApiModelProperty("组织名称")
    private String orgName;
    /**
     * 组织编号
     */
    @ApiModelProperty("组织编号")
    private String orgCode;

    @ApiModelProperty("组织英文名称")
    private String orgNameEn;

    @ApiModelProperty("组织代码")
    private String orgNo;

    @ApiModelProperty("统一组织社会信用代码")
    private String businessLicense;

    @ApiModelProperty("法人中文姓名")
    private String legalPersonCn;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("电子邮箱")
    private String email;

    @ApiModelProperty("公司传真")
    private String fax;

    @ApiModelProperty("企业网址")
    private String website;

    @ApiModelProperty("组织状态 0启用 1停用")
    private Integer isEnabled;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("创建人姓名")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 是否有公章
     */
    @ApiModelProperty("是否有公章,true 已上传 false 未上传")
    private Boolean sealStatus;
    private String sealStatusName;


}
