package com.huake.erp.business.vo.resp.purchase;

import com.huake.erp.business.entity.BizChatGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购询价单报价之后返回数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购询价单报价之后返回数据实体类")
public class BizPurInquiryQuotedRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 7471767515109601506L;

    @ApiModelProperty("报价的产品名称，多个以逗号分隔")
    private String productNames;

    @ApiModelProperty("报价的群组信息")
    private BizChatGroup chatGroup;

}
