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
 * 展会公共选项表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_option")
@ApiModel("展会公共选项表")
public class MarketingExhibitionOption extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8038046584979110830L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("选项类型：1展会类别 2频次 3期数")
    private Integer optionType;

    @ApiModelProperty("选项名称")
    private String optionName;

    @ApiModelProperty("父级选项ID")
    private Long parentId;

    @ApiModelProperty("排序号")
    private Integer sortNo;

    @ApiModelProperty("是否系统内置：0否 1是")
    private Integer systemFlag;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
