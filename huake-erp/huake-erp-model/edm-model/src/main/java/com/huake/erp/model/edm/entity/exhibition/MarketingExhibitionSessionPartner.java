package com.huake.erp.model.edm.entity.exhibition;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 展会届次合作方表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_session_partner")
@ApiModel("展会届次合作方表")
public class MarketingExhibitionSessionPartner extends BaseModel {

    @Serial
    private static final long serialVersionUID = -4167647461151376141L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("届次ID")
    private Long exhibitionSessionId;

    @ApiModelProperty("合作方类型：1主办方 2承办方")
    private Integer partnerType;

    @ApiModelProperty("合作方名称")
    private String partnerName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("邮箱")
    private String contactEmail;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
