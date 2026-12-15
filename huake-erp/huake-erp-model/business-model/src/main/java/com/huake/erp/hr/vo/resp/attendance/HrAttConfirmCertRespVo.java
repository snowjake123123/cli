package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤确认凭证及员工端确认记录响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmCertRespVo {
    @ApiModelProperty("确认凭证ID；本人列表中尚无凭证的已发送/已撤回记录为空，打开确认详情使用confirmEmployeeId")
    private Long id;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("发送快照ID")
    private Long snapshotId;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("员工工号")
    private String employeeNo;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("员工当前账号头像路径，仅管理端凭证详情填充；无头像返回空字符串，不属于历史快照")
    private String profilePhoto;
    @ApiModelProperty("部门名称")
    private String deptName;
    @ApiModelProperty("考勤月份，格式 yyyy-MM")
    private String statMonth;
    @ApiModelProperty("发送次数；0表示未发送底稿")
    private Integer sendTimes;
    @ApiModelProperty(value = "发送版本号，按该人员的发送次数生成", example = "v1")
    private String versionNo;
    @ApiModelProperty("发送状态：2已发送 3已撤回；本人列表无凭证行取当前人员状态，有凭证行取该凭证版本状态")
    private Integer sendStatus;
    @ApiModelProperty("确认状态：1未确认 2已确认；本人列表无凭证记录取人员当前状态，历史凭证固定2，撤回后仍保留")
    private Integer confirmStatus;
    @ApiModelProperty("计划发送时间；当前为立即发送，未保存独立计划时间，管理端详情及本人列表均返回空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planSendTime;
    @ApiModelProperty("实际发送时间；有凭证取该发送快照创建时间，本人列表无凭证记录取当前人员发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date sendTime;
    @ApiModelProperty("确认方式：1员工点击确认 2系统自动确认")
    private Integer confirmType;
    @ApiModelProperty("是否调取本人签名：0否 1是")
    private Integer signatureFlag;
    @ApiModelProperty("签名版本标识；自动确认时为空")
    private String signatureVersion;
    @ApiModelProperty("该发送版本的计划确认时间（计划自动确认时间），员工提前点击确认仍保留；未开启自动确认或历史未留存时为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planAutoConfirmTime;
    @ApiModelProperty("该发送版本的实际确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date confirmTime;
    @ApiModelProperty("凭证状态：1有效 2已失效；尚未生成凭证时为空，不代表已失效")
    private Integer certStatus;
    @ApiModelProperty("凭证失效原因")
    private String invalidReason;
    @ApiModelProperty("凭证失效时间；有效时为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date invalidTime;

    public String getVersionNo() {
        if (sendTimes != null) {
            return "v" + sendTimes;
        }
        return versionNo;
    }

    @ApiModelProperty("持久化凭证编号")
    private String certNo;
    @ApiModelProperty("签名版本保存时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date signatureSavedTime;
    @ApiModelProperty("历史签名路径，仅服务端使用")
    @JsonIgnore
    private String signaturePath;
    @ApiModelProperty("历史签名文件摘要，仅服务端使用")
    @JsonIgnore
    private String signatureMd5;
    @ApiModelProperty("撤回类型：1管理员手工 2系统自动；历史未留存为空")
    private Integer withdrawType;
    @ApiModelProperty("失效触发信息快照")
    private String invalidSource;
}
