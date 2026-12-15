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
 * 展会主表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition")
@ApiModel("展会主表")
public class MarketingExhibition extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5689493619344229072L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会名称")
    private String name;

    @ApiModelProperty("展会简称")
    private String shortName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("别名，逗号分隔")
    private String aliasNames;

    @ApiModelProperty("官网")
    private String officialWebsite;

    @ApiModelProperty("展会简介")
    private String introduction;

    @ApiModelProperty("数据来源：1用户创建 2平台创建")
    private Integer sourceType;

    @ApiModelProperty("展会状态：1未开始 2进行中 3待确认 4已结束")
    private Integer exhibitionStatus;

    @ApiModelProperty("展会状态刷新时间")
    private Date statusRefreshTime;

    @ApiModelProperty("当前选中届次ID")
    private Long selectedSessionId;

    @ApiModelProperty("乐观锁版本")
    private Integer version;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
