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
import java.util.Date;

/**
 * 展会拜访联系人。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_visit_contact")
@ApiModel(description = "展会拜访联系人")
public class MarketingExhibitionVisitContact extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5448361871332890789L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("拜访记录ID")
    private Long visitId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("职务")
    private String positionName;

    @ApiModelProperty("出生日期")
    private Date birthDate;

    @ApiModelProperty("日历类型")
    private String calendarType;

    @ApiModelProperty("客户来源")
    private String customerSource;

    @ApiModelProperty("星级标签")
    private String starLevel;

    @ApiModelProperty("固定座机")
    private String telephone;

    @ApiModelProperty("联系电话")
    private String mobile;

    @ApiModelProperty("工作电话")
    private String workPhone;

    @ApiModelProperty("联系邮箱")
    private String email;

    @ApiModelProperty("主联系人")
    private Integer primaryFlag;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
