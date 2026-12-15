package com.huake.erp.business.controller.supply;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanProductReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 供货计划单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Api(tags = "供货计划单接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "supply/plan/product")
public class BizSupplyPlanProductController {

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    @ApiOperation("分页查询供货计划单产品信息")
    @PostMapping("/page")
    public BaseResult<Page<BizSupplyPlanProduct>> page(@RequestBody BizSupplyPlanProductReqVo reqVo) {
        return BaseResult.ofSuccess(supplyPlanProductService.page(reqVo));
    }

    /**
     * 修改
     *
     * @param supplyPlanId 供货计划单id
     * @return 供货计划单产品信息
     */
    @ApiOperation("获取供货计划单产品信息")
    @GetMapping("/list/{supplyPlanId}")
    public BaseResult<List<BizSupplyPlanProduct>> getProductBySupplyPlanId(@PathVariable Long supplyPlanId) {
        return BaseResult.ofSuccess(supplyPlanProductService.getDisplayProductBySupplyPlanId(supplyPlanId));
    }

}
