package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Getter
@Setter
public class ChatContactAssociatedCustomerArchiveRespVo implements Serializable {

    @ApiModelProperty("主关联客户信息")
    private PrimaryAssociatedCustomerInfo primaryAssociatedCustomerInfo;

    @ApiModelProperty("主关联客户联系人数量")
    private Integer primaryAssociatedCustomerContactCount;

    @ApiModelProperty("普通关联客户信息")
    private List<GeneralAssociatedArchiveInfo> generalAssociatedCustomerInfos;

}
