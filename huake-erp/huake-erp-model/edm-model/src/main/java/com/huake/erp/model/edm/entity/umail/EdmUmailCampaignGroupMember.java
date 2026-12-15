package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件营销活动客群快照（单表成员）
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName(value = "edm_umail_campaign_group_member")
@ApiModel(value = "EdmUmailCampaignGroupMember", description = "邮件营销活动客群快照")
public class EdmUmailCampaignGroupMember implements Serializable {

    @Serial
    private static final long serialVersionUID = -7453252082795722248L;

    @ApiModelProperty("ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("活动ID")
    private Long campaignId;

    @ApiModelProperty("客群ID")
    private Long groupId;

    @ApiModelProperty("数据ID（关联客户/线索原始数据）")
    private Long dataId;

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

    @ApiModelProperty("客户名称")
    private String dataName;

    @ApiModelProperty("客户状态：0:常规状态1:公海池")
    private Integer dataStatus;

    @ApiModelProperty("邮箱类型：1联系邮箱 2备份邮箱")
    private Integer mailType;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}
