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
 * 展会标签关系表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_tag_rel")
@ApiModel("展会标签关系表")
public class MarketingExhibitionTagRel extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5653829902075700410L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("标签ID")
    private Long tagId;

    @ApiModelProperty("标签范围：1组织标签 2系统标签")
    private Integer tagScope;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
