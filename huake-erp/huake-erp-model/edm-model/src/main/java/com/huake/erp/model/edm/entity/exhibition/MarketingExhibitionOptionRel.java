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
 * 展会公共选项关系表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_option_rel")
@ApiModel("展会公共选项关系表")
public class MarketingExhibitionOptionRel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1892081667654852806L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("选项ID")
    private Long optionId;

    @ApiModelProperty("选项类型：1展会类别 2频次")
    private Integer optionType;

    @ApiModelProperty("选项名称快照")
    private String optionName;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
