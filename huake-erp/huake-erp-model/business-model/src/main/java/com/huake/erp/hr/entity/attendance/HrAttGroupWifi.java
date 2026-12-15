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

/**
 * 行政考勤组Wi-Fi引用，同BSSID可被多组引用。
 *
 * <p>持久化关联不可变组版本，来源ID仅用于管理引用；运行使用本行冻结内容。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName("hr_att_group_wifi")
@ApiModel("行政考勤组Wi-Fi引用")
public class HrAttGroupWifi extends BaseModel {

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

    @ApiModelProperty("Wi-Fi采集ID（hr_att_wifi.id）")
    private Long wifiId;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
    /**
     * 保存时冻结的SSID。
     */
    @ApiModelProperty("SSID")
    private String ssid;

    /**
     * 保存时冻结的BSSID。
     */
    @ApiModelProperty("BSSID")
    private String bssid;
}
