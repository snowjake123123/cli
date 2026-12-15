package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCarrierServiceItemService;
import com.huake.erp.bp.vo.req.BpCarrierServiceItemReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierServiceItemPageVo;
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
import java.util.List;

/**
 * 承运商服务项目控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Api(tags = "承运商服务项目信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "carrier/service")
public class BpCarrierServiceItemController {

    @Resource
    private BpCarrierServiceItemService serviceItemService;

    /**
     * 根据承运商id查询服务项目列表
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @return 服务项目列表
     */
    @ApiOperation("根据承运商id查询服务项目列表")
    @PostMapping("/list")
    public BaseResult<Page<BpCarrierServiceItemPageVo>> findList(
            @RequestBody BpCarrierServiceItemReqVo carrierServiceItemReqVo) {
        return serviceItemService.findList(carrierServiceItemReqVo);
    }

    /**
     * 查询全部承运商服务项目
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @return 服务项目列表
     */
    @ApiOperation("查询全部承运商服务项目")
    @PostMapping("/all")
    public BaseResult<List<BpCarrierServiceItemPageVo>> findAll(
            @RequestBody BpCarrierServiceItemReqVo carrierServiceItemReqVo) {
        return serviceItemService.findAll(carrierServiceItemReqVo);
    }

    /**
     * 根据id获取服务项目信息
     *
     * @param id 服务项目id
     * @return 服务项目信息
     */
    @ApiOperation("根据id获取服务项目信息")
    @PostMapping("/get/{id}")
    public BaseResult<BpCarrierServiceItemPageVo> findById(@PathVariable("id") String id) {
        return serviceItemService.getById(id);
    }


}
