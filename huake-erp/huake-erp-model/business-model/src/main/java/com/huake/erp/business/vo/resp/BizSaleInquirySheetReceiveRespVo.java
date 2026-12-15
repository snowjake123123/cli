package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 询价单接收人信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-31
 */
@Getter
@Setter
@ToString
@ApiModel("询价单接收人信息实体类")
public class BizSaleInquirySheetReceiveRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8228739359662553199L;

    private Long userId;
    private String realName;
}
