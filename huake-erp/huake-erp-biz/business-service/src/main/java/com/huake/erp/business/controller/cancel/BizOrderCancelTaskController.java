package com.huake.erp.business.controller.cancel;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.cancel.BizOrderCancelTaskService;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelCheckSearchVo;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskDetailVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskVO;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 订单作废待办管理
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@RestController
@Api(tags = "订单作废待办管理")
@RequestMapping(ApiUrlConstant.BIZ + "order/cancel")
public class BizOrderCancelTaskController {

    @Resource
    private BizOrderCancelTaskService orderCancelTaskService;


    /**
     * 作废待办列表查询接口
     *
     * @param pageVO 作废订单参数
     * @return 是否发起成功
     */
    @ApiOperation("作废待办列表查询接口")
    @PostMapping("task/page")
    public BaseResult<Page<BizOrderCancelTaskVO>> getTaskPage(@RequestBody PageVO pageVO) {
        return BaseResult.ofSuccess(orderCancelTaskService.getTaskPage(pageVO));
    }


    /**
     * 作废待办详情
     *
     * @param taskId 待办ID
     * @return 作废待办详情
     * @see BizOrderCancelTaskDetailVO
     */
    @ApiOperation("作废待办详情")
    @GetMapping("task/detail/{taskId}")
    public BaseResult<BizOrderCancelTaskDetailVO> getTaskDetail(@PathVariable("taskId") Long taskId) {
        return orderCancelTaskService.getTaskDetail(taskId);
    }


    /**
     * 订单记录
     *
     * @param reqVo 订单入参
     * @return 订单记录
     */
    @ApiOperation("订单记录")
    @PostMapping("record")
    public BaseResult<Page<BizOrderCancelTaskDetailVO>> orderRecord(@Validated @RequestBody BizOrderCancelCheckSearchVo reqVo) {
        return BaseResult.ofSuccess(orderCancelTaskService.getFlowTaskRecordPage(reqVo));
    }


}

