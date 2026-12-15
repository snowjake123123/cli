package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.Date;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 新增手动新增单空普通产品卡的精简结果。
 *
 * @author kimi0614
 * @since 2026-10-28
 */
@Getter
@Setter
@ApiModel(description = "新增手动新增单空普通产品卡结果")
public class InqPurInquiryPersonalProductCreateRespVo {

    /**
     * 新增普通产品卡真实主键，后续保存、报价资料和附件使用此值。
     */
    @ApiModelProperty(value = "新增普通产品卡主键")
    private Long inquiryProductId;

    /**
     * 实际持久化的卡片创建时间，Asia/Shanghai。
     */
    @ApiModelProperty(value = "卡片创建时间，yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
