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
 * 展会标签表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_tag")
@ApiModel("展会标签表")
public class MarketingExhibitionTag extends BaseModel {

    @Serial
    private static final long serialVersionUID = 3426582266913049481L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("标签范围：1组织标签 2系统标签")
    private Integer tagScope;

    @ApiModelProperty("标签名称")
    private String tagName;

    @ApiModelProperty("标签颜色")
    private String color;

    @ApiModelProperty("系统内置标签编码")
    private String tagCode;

    @ApiModelProperty("来源：1用户创建 2爬虫写入 3系统初始化")
    private Integer sourceType;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
