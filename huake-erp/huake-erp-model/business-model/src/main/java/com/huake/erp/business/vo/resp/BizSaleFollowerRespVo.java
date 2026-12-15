package com.huake.erp.business.vo.resp;

import lombok.Data;

@Data
public class BizSaleFollowerRespVo {
    private Long saleId;
    private Long followerId;
    private String followerName;
}
