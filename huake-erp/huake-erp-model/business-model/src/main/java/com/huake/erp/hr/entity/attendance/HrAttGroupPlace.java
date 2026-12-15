package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 行政考勤组地点引用，同一地点在不同组可有不同有效范围。
 *
 * <p>持久化关联不可变组版本，来源ID仅用于管理引用；运行使用本行冻结内容。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName("hr_att_group_place")
@ApiModel("行政考勤组地点引用")
public class HrAttGroupPlace extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "内存派生稳定组ID，不落库", hidden = true)
    @TableField(exist = false)
    private Long groupId;

    /**
     * 所属不可变组版本，不冗余稳定组ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("考勤地点ID（hr_att_place.id）")
    private Long placeId;

    @ApiModelProperty("有效范围（米）")
    private Integer validRangeMeter;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
    /**
     * 保存时冻结的地点名称。
     */
    @ApiModelProperty("地点名称")
    private String placeName;

    /**
     * 保存时冻结的地点地址。
     */
    @ApiModelProperty("地点地址")
    private String address;

    /**
     * 保存时冻结的经度。
     */
    @ApiModelProperty("经度")
    private BigDecimal longitude;

    /**
     * 保存时冻结的纬度。
     */
    @ApiModelProperty("纬度")
    private BigDecimal latitude;
}
