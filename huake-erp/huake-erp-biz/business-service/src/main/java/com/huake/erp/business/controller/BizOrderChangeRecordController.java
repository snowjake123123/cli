package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizEditRecord;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.vo.BizOrderChangeBatchReqVo;
import com.huake.erp.business.vo.req.BizOrderChangeReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
import java.util.List;

/**
 * 费用信息关联表(BizCost)表控制层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "change/record")
@Api(tags = "订单变更记录")
public class BizOrderChangeRecordController {

    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;

    /**
     * 查询订单变更记录
     *
     * @param reqVo 查询参数
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询订单变更记录")
    public BaseResult<Page<BizOrderChangeRecord>> getChangeRecord(@Validated @RequestBody BizOrderChangeReqVo reqVo) {
        return orderChangeRecordService.getChangeRecord(reqVo);
    }

    /**
     * 查询订单变更记录-新版
     *
     * @param reqVo 查询参数
     * @return 查询结果
     */
    @PostMapping("page/new")
    @ApiOperation(value = "查询订单变更记录-新版")
    public BaseResult<Page<BizOrderChangeRecord>> getChangeRecordNew(@Validated @RequestBody BizOrderChangeBatchReqVo reqVo) {
        return orderChangeRecordService.getChangeRecordNew(reqVo);
    }


    /**
     * 查询订单变更详情
     *
     * @param recordId 查询参数
     * @return 查询结果
     */
    @GetMapping("detail/{recordId}")
    @ApiOperation(value = "查询订单变更详情")
    public BaseResult<List<BizEditRecord>> getChangeRecordDetail(@PathVariable("recordId") Long recordId) {
        return orderChangeRecordService.getChangeRecordDetail(recordId);
    }


}

