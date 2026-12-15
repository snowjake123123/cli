package com.huake.erp.common.service;

import com.huake.erp.common.dao.BizCommonOrderQueryMapper;
import com.huake.erp.common.vo.BizCommonOrderInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
@Slf4j
public class BizCommonOrderQueryService {

    @Resource
    private BizCommonOrderQueryMapper commonOrderQueryMapper;

    /**
     * 根据单据ID与类型查询单据信息
     *
     * @param orderId   单据ID
     * @param orderType 单据类型
     * @return {@link BizCommonOrderInfo }
     */
    public BizCommonOrderInfo queryOrderInfo(Long orderId, Integer orderType) {
        return commonOrderQueryMapper.queryOrderInfo(orderId, orderType);
    }

}
