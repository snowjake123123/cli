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
 * 展会星标关系表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_favorite")
@ApiModel("展会星标关系表")
public class MarketingExhibitionFavorite extends BaseModel {

    @Serial
    private static final long serialVersionUID = -3563943082265532836L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("星标时间")
    private Date favoriteTime;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
