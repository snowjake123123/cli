package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ApiModel(value = "OrderUserInfo", description = "OrderUserInfo提示信息对象")
public class OrderUserInfo {

    /**
     * 创建人
     */
    private Long createBy;
    /**
     * 制单人
     */
    private Long preparedBy;
    /**
     * 跟单人
     */
    private Long followerId;
    /**
     * 协作人
     */
    private Long cooperationBy;

    /**
     * 源单制单人
     */
    private Long sourcePreparedBy;

}
