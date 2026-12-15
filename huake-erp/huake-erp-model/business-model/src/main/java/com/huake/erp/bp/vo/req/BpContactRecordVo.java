package com.huake.erp.bp.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 业务伙伴联系记录信息(cu)实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴联系记录信息(cu)实体类")
public class BpContactRecordVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7090878526149598774L;

    @ApiModelProperty("当前关联对象ID")
    private Long currentObjId;

    @ApiModelProperty("关联id，供货商/承运商/服务商id")
    private Long objId;

    @ApiModelProperty("关联类型;0：供货商，1：承运商，2：服务商")
    private Integer objType;

    @ApiModelProperty("记录主题")
    private String recordTheme;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系方式")
    private Long contactType;

    @ApiModelProperty("联系方式名称")
    private String contactTypeName;

    @ApiModelProperty("联系ID")
    private String contactNum;

    @ApiModelProperty("跟进方式id")
    private Long followUpModeId;

    @ApiModelProperty("跟进方式名称")
    private String followUpModeName;

    @ApiModelProperty("联系方向;1:进，2:出")
    private Integer isInto;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("跟进内容")
    private String content;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("附件id集合")
    private List<BizFileReq> fileReqs;

    @ApiModelProperty("联系人信息回填对象")
    private ContactTypeFiledValue contactTypeFiledValue;


}
