package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.vo.req.BizArrivalWarnReqVo;
import com.huake.erp.business.vo.resp.BizArrivalWarnPageVo;
import com.huake.erp.business.vo.resp.BizArrivalWarnRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 入库通知单控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-06
 */
@Api(tags = "入库通知单")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "arrival_warn")
public class BizArrivalWarnController {

    @Resource
    private BizArrivalWarnService bizArrivalWarnService;

    /**
     * 获取详情
     *
     * @param id 入库通知单id
     * @return 入库通知单信息
     */
    @ApiOperation("获取详情")
    @PostMapping("/get/{id}")
    public BaseResult<BizArrivalWarnRespVo> getById(@PathVariable("id") Long id) {
        return bizArrivalWarnService.findById(id);
    }

    /**
     * 列表
     *
     * @param reqVo 查询参数
     * @return 列表信息
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<BizArrivalWarnPageVo>> findList(@RequestBody BizArrivalWarnReqVo reqVo) {
        return bizArrivalWarnService.listArrivalWarn(reqVo);
    }

}
