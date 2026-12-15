package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * APP 工作签到签退参数（跟进字段与签退同事务原子提交）。
 *
 * @author lwk
 * @since 2026-09-28
 */
@Getter
@Setter
@ApiModel("APP工作签到签退参数")
public class HrAttSignInSignOutReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("签到记录ID（幂等键，必填）")
    private Long signInId;

    @ApiModelProperty("签退地址名称")
    @Size(max = 512)
    private String signOutAddress;

    @ApiModelProperty("签退经度")
    private BigDecimal signOutLongitude;

    @ApiModelProperty("签退纬度")
    private BigDecimal signOutLatitude;

    @ApiModelProperty("签退定位精度，单位米")
    private BigDecimal signOutAccuracy;

    @ApiModelProperty("签退照片，仅允许新增附件")
    private BizFileReq signOutFileReq;

    @ApiModelProperty("切换为无对象通用跟进：0否（默认） 1是；对象失效时由用户在跟进页显式选择，服务端不静默替换")
    private Integer generalFollowUpFlag;

    @ApiModelProperty("联系人id，对齐 bp_contact_record.contact_id（仅客户/供应商/承运商/服务商有效）")
    private Long contactId;

    @ApiModelProperty("联系人姓名，对齐 bp_contact_record.contact_name")
    private String contactName;

    @ApiModelProperty("联系方式类型ID，对齐 bp_contact_record.contact_type")
    private Long contactType;

    @ApiModelProperty("联系方式名称快照，对齐 bp_contact_record.contact_type_name")
    private String contactTypeName;

    @ApiModelProperty("跟进方式ID，对齐 bp_contact_record.follow_up_mode_id")
    private Long followUpModeId;

    @ApiModelProperty("跟进方式名称快照，对齐 bp_contact_record.follow_up_mode_name")
    private String followUpModeName;

    @ApiModelProperty("联系方向：1进 2出，由前端默认并提交，服务端不补默认值")
    private Integer isInto;

    @ApiModelProperty("跟进内容，要求跟进时必填，1~500字")
    @Size(max = 500, message = "{Size.HrAttSignInSignOutReqVo.content}")
    private String content;

    @ApiModelProperty("跟进附件，仅客户/供应商/承运商/服务商且未切换通用跟进时使用；线索、无对象和通用跟进忽略")
    private BizFileReq followUpFileReq;
}
