package com.huake.erp.business.controller;

import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.business.vo.req.BizOrderLockReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 业务中心锁单通用接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-26
 */
@Api(tags = "业务中心锁单通用接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "lock")
public class BizOrderLockController {

    @Resource
    private BizOrderLockService orderLockService;

    /**
     * 锁单操作
     *
     * @param reqVo 锁单参数
     * @return 成功-true 失败-false-响应提示信息
     */
    @ApiOperation("锁单操作")
    @PostMapping("/latch")
    public BaseResult<Object> latch(@Validated @RequestBody BizOrderLockReqVo reqVo) {
        return orderLockService.orderLock(reqVo);
    }

    /**
     * 释放锁操作
     *
     * @param reqVo 锁参数
     * @return 是否成功
     */
    @ApiOperation("释放锁操作")
    @PostMapping("/unLatch")
    public BaseResult<Object> unLatch(@Validated @RequestBody BizOrderLockReqVo reqVo) {
        return orderLockService.orderUnlock(reqVo);
    }

}
