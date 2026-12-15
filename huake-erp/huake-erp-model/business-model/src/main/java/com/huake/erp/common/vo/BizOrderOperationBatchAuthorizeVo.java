package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单操作权限校验增加
 *
 * @author heyangyang
 * @since 2025-06-11
 */

@Getter
@Setter
@ApiModel(value = "BizOrderOperationBatchAuthorizeVo", description = "BizOrderOperationBatchAuthorizeVo提示信息对象")
public class BizOrderOperationBatchAuthorizeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1405342545108713554L;

    private List<OrderUserInfo> userInfoList = new ArrayList<>();

    public BizOrderOperationBatchAuthorizeVo buildWithUser(Long createBy, Long preparedBy, Long cooperationBy) {
        userInfoList.forEach(item -> {
            item.setCreateBy(createBy);
            item.setPreparedBy(preparedBy);
            item.setCooperationBy(cooperationBy);
        });
        return this;
    }

}

