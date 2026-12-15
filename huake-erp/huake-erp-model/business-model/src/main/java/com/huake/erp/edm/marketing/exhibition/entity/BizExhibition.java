package com.huake.erp.edm.marketing.exhibition.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 展会信息表（数据来源：世展网国内展会列表）
 *
 * @author workbuddy
 * @since 2026-07-09
 */
@Data
@TableName(value = "biz_exhibition")
@ApiModel(value = "BizExhibition", description = "展会信息表（爬取自世展网国内展会）")
public class BizExhibition implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "源站展会ID（shifair 详情页ID）")
    private Long sourceId;

    @ApiModelProperty(value = "展会名称（已去除年份前缀）")
    private String name;

    @ApiModelProperty(value = "展会原始名称（含年份前缀）")
    private String rawName;

    @ApiModelProperty(value = "详情页链接")
    private String detailUrl;

    @ApiModelProperty(value = "展会图片链接")
    private String imageUrl;

    @ApiModelProperty(value = "开始日期")
    private LocalDate startDate;

    @ApiModelProperty(value = "结束日期")
    private LocalDate endDate;

    @ApiModelProperty(value = "举办时间文本")
    private String dateText;

    @ApiModelProperty(value = "展会状态文本")
    private String statusText;

    @ApiModelProperty(value = "规模")
    private String scale;

    @ApiModelProperty(value = "观众数")
    private String audience;

    @ApiModelProperty(value = "举办地点")
    private String area;

    @ApiModelProperty(value = "热度")
    private Integer heat;

    @ApiModelProperty(value = "展会名称（详情页，含中英文）")
    private String detailName;

    @ApiModelProperty(value = "展会行业（如 电力、能源）")
    private String industry;

    @ApiModelProperty(value = "举办周期（如 1年1届）")
    private String period;

    @ApiModelProperty(value = "展会介绍（详情页正文）")
    private String introduction;

    @ApiModelProperty(value = "展会简介（meta description 摘要）")
    private String brief;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
