package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 本人指定日实际有效打卡节点，两端共用且独立于管理端考勤记录契约。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人实际有效打卡节点")
public class HrAttMyNodeRespVo {

    /**
     * 实际有效节点ID。
     */
    @ApiModelProperty("实际有效节点ID")
    private Long nodeId;

    /**
     * 原班次段号，中途或合并节点可能为空。
     */
    @ApiModelProperty("原班次段号，中途或合并节点可能为空")
    private Integer segmentNo;

    /**
     * 打卡方向：1上班 2下班。
     */
    @ApiModelProperty("打卡方向：1上班 2下班")
    private Integer nodeDirection;

    /**
     * 节点场景：1班次 2加班。
     */
    @ApiModelProperty("节点场景：1班次 2加班")
    private Integer nodeScene;

    /**
     * 节点来源枚举值。
     */
    @ApiModelProperty("节点来源枚举值")
    private Integer nodeSource;

    /**
     * 原基础班次应打时间，中途新增节点为空，上海时区。
     */
    @ApiModelProperty("原基础班次应打时间，中途新增节点为空，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date shiftScheduledTime;

    /**
     * 真正应打卡时间，包含跨日日期，上海时区。
     */
    @ApiModelProperty("真正应打卡时间，包含跨日日期，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date scheduledTime;

    /**
     * 当前实际打卡时间，缺卡为空，上海时区。
     */
    @ApiModelProperty("当前实际打卡时间，缺卡为空，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualTime;

    /**
     * 应打卡节点的考勤判定，未判定或豁免时为空。
     */
    @ApiModelProperty("节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;

    /**
     * 是否豁免打卡，1表示无需打卡。
     */
    @ApiModelProperty("是否豁免打卡：0否 1是")
    private Integer exemptFlag;

    /**
     * 节点豁免类型。
     */
    @ApiModelProperty("节点豁免类型")
    private Integer exemptType;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;


    /**
     * 当前匹配的有效打卡事实ID。
     */
    @ApiModelProperty("当前匹配的有效打卡事实ID")
    private Long eventId;

    /**
     * 打卡方式：1定位 2Wi-Fi。
     */
    @ApiModelProperty("打卡方式：1定位 2Wi-Fi")
    private Integer punchMethod;

    /**
     * 是否外勤：0否 1是。
     */
    @ApiModelProperty("是否外勤：0否 1是")
    private Integer fieldFlag;

    /**
     * 当前有效打卡事实的地点名称。
     */
    @ApiModelProperty("当前有效打卡事实的地点名称")
    private String locationName;

    /**
     * 当前有效打卡事实是否由更新操作产生：0否、1是，无有效事实或历史未记录时为空。
     */
    @ApiModelProperty("当前打卡是否由更新产生：0否 1是，无有效事实或历史未知为空")
    private Integer updatedFlag;

    /**
     * 当前有效打卡事实保存的Wi-Fi名称快照；未记录时为空，不使用当前组配置兜底。
     */
    @ApiModelProperty("当前有效打卡事实的Wi-Fi名称，未记录时为空")
    private String wifiSsid;
}
