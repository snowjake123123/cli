package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 供货商档案-询价单记录列表分页查询VO
 *
 * @author kimi
 * @since 2026-07-03
 **/

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "供货商档案-询价单记录列表分页查询VO", value = "InqSupplierInquiryRecordReqVo")
public class InqSupplierInquiryRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 2282317693022453971L;

    @ApiModelProperty(value = "供应商id")
    private Long supplierId;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

}
