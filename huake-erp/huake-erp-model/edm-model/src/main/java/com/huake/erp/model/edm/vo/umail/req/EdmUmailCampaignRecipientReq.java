package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 活动自定义收件人请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignRecipientReq", description = "活动自定义收件人请求")
public class EdmUmailCampaignRecipientReq implements Serializable {


    @Serial
    private static final long serialVersionUID = -3268486852031626554L;

    @ApiModelProperty("客群ID")
    private Long groupId;

    @ApiModelProperty("数据ID（关联客户/线索原始数据）")
    private Long dataId;

    @ApiModelProperty("数据名称")
    private String dataName;

    @ApiModelProperty("客户状态：0:常规状态1:公海池")
    private Integer dataStatus;

    @ApiModelProperty("数据来源：1客户 2线索 3新增 4导入")
    private Integer source;

    @ApiModelProperty("邮箱地址")
    private String mail;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("性别")
    private String sex;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("国家")
    private String country;

    @ApiModelProperty("邮箱类型：1联系邮箱 2备份邮箱")
    private Integer mailType;
}
