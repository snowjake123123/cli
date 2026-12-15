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
 * 展会届次表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_session")
@ApiModel("展会届次表")
public class MarketingExhibitionSession extends BaseModel {

    @Serial
    private static final long serialVersionUID = 6656438070221799974L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届数")
    private String sessionNo;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("季节：1春季 2夏季 3秋季 4冬季")
    private Integer season;

    @ApiModelProperty("期数选项ID")
    private Long periodOptionId;

    @ApiModelProperty("期数名称快照")
    private String periodName;

    @ApiModelProperty("届次展示名称")
    private String sessionName;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家 id")
    private Long countryId;

    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家名称")
    private String countryName;

    /**
     * 所属国家英文名称
     */
    @ApiModelProperty("所属国家英文名称")
    private String countryNameEn;

    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    private Long provinceId;

    /**
     * 所属省份|所在州 名称
     */
    @ApiModelProperty("所属省份|所在州 名称")
    private String provinceName;

    /**
     * 所属省份|所在州英文名称
     */
    @ApiModelProperty("所属省份|所在州英文名称")
    private String provinceNameEn;

    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    private Long cityId;

    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 名称")
    private String cityName;

    /**
     * 所在城市英文名称
     */
    @ApiModelProperty("所在城市英文名称")
    private String cityNameEn;

    @ApiModelProperty("展馆")
    private String venue;

    @ApiModelProperty("详细地址")
    private String address;

    @ApiModelProperty("数据来源：1用户创建 2平台创建")
    private Integer sourceType;

    @ApiModelProperty("乐观锁版本")
    private Integer version;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
