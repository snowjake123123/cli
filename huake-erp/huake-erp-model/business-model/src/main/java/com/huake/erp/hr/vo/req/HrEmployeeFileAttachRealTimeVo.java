package com.huake.erp.hr.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString(callSuper = true)
public class HrEmployeeFileAttachRealTimeVo implements Serializable {

    @ApiModelProperty("附件对应的objId")
    private Long objId;

    @ApiModelProperty("附件对应的objType")
    private Integer objType;

    @ApiModelProperty("上传的附件以及正文附件处理")
    private BizFileReq fileAttachment;
}
