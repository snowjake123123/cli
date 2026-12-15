package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤Wi-Fi采集（组织级，APP 现场采集，PC 只读）。
 *
 * <p>打卡同时匹配 SSID 与 BSSID；同一组织 BSSID 唯一（uk_ten_org_bssid），
 * 同 BSSID 重新采集按覆盖处理（仅改备注不影响匹配）。</p>
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@TableName("hr_att_wifi")
@ApiModel("行政考勤Wi-Fi采集（组织级）")
public class HrAttWifi implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("Wi-Fi名称SSID")
    private String ssid;

    @ApiModelProperty("Wi-Fi设备标识BSSID")
    private String bssid;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("采集人ID")
    private Long collectBy;

    @ApiModelProperty("采集时间")
    private Date collectTime;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @ApiModelProperty("修改时间")
    private Date updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}