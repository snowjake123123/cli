package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.service.WmsTakeStockPlanService;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPlanReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPlanVo;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckPlanPageVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckPlanRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 库存盘点计划接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Api(tags = "库存盘点计划接口")
@RestController
@RequestMapping(ApiUrlConstant.WMS + "take_stock/plan")
public class WmsTakeStockPlanController {

    @Resource
    private WmsTakeStockPlanService takeStockPlanService;

    /**
     * 新增盘点计划单
     *
     * @param planReq 盘点计划参数实体类
     * @return 是否成功
     */
    @ApiOperation("新增盘点计划单")
    @PostMapping("/insert")
    @SysLog(value = "新增盘点计划单", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Validated @RequestBody WmsInventoryCheckPlanVo planReq) {
        return takeStockPlanService.insert(planReq);
    }

    /**
     * 删除盘点计划单
     *
     * @param ids 计划单ids
     * @return 是否成功
     */
    @ApiOperation("删除盘点计划单")
    @PostMapping("/delete")
    @SysLog(value = "删除盘点计划单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return takeStockPlanService.delete(ids);
    }

    /**
     * 修改盘点计划单
     *
     * @param id      计划单id
     * @param planReq 修改后计划单信息
     * @return 是否成功
     */
    @ApiOperation("修改盘点计划单")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改盘点计划单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id, @RequestBody WmsInventoryCheckPlanVo planReq) {
        return takeStockPlanService.edit(id, planReq);
    }

    /**
     * 分页查询库存盘点计划单列表
     *
     * @param reqVo 查询参数
     * @return 库存盘点计划单列表
     */
    @ApiOperation("分页查询库存盘点计划单列表")
    @PostMapping("/list")
    public BaseResult<Page<WmsInventoryCheckPlanPageVo>> findList(@RequestBody WmsInventoryCheckPlanReqVo reqVo) {
        return takeStockPlanService.findList(reqVo);
    }

    /**
     * 根据id查询详情
     *
     * @param id 计划单id
     * @return 计划单详情
     */
    @ApiOperation("根据id查询详情")
    @PostMapping("/get/{id}")
    public BaseResult<WmsInventoryCheckPlanRespVo> findById(@PathVariable("id") Long id) {
        return takeStockPlanService.findById(id);
    }

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id     计划单id
     * @param pageVO 分页参数
     * @return 产品列表
     */
    @ApiOperation("产品信息查看按钮")
    @PostMapping("/product/plan/{id}")
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByPlanId(@PathVariable("id") Long id,
                                                                       @RequestBody PageVO pageVO) {
        return takeStockPlanService.findPdsByPlanId(id, pageVO);
    }

    /**
     * 计划单生成盘点单
     *
     * @param id 计划单id
     * @return 是否成功
     */
    @ApiOperation("计划单生成盘点单")
    @PostMapping("/generate/{id}")
    @SysLog(value = "计划单生成盘点单", logType = LogEnumType.INSERT)
    public BaseResult<Object> generate(@PathVariable("id") Long id) {
        return takeStockPlanService.generate(id);
    }

    /**
     * 根据仓库id获取该仓库所有产品信息（全盘：不分页）
     *
     * @param id 仓库id
     * @return 产品信息
     */
    @ApiOperation("根据仓库id获取该仓库所有产品信息（全盘）")
    @PostMapping("/product/all/{id}")
    public BaseResult<List<WmsCheckProductPageRespVo>> findPdsByWarehouseId(@PathVariable("id") Long id) {
        return takeStockPlanService.findPdsByWarehouseId(id);
    }

    /**
     * 根据仓库id获取该仓库所有产品信息（分页候选）
     *
     * @param id     仓库id
     * @param pageVO 分页参数
     * @return 产品信息
     */
    @ApiOperation("(分页)根据仓库id获取该仓库所有产品信息")
    @PostMapping("/product/warehouse/{id}")
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByWarehouseId(@PathVariable("id") Long id,
                                                                            @RequestBody PageVO pageVO) {
        return takeStockPlanService.findPdsByWarehouseId(id, pageVO);
    }

    /**
     * 校验计划单所选商品
     *
     * @param warehouseId 仓库id
     * @param ids         产品ids
     * @return 是否可选
     */
    @ApiOperation("校验计划单所选商品")
    @PostMapping("/verify/status/{warehouseId}")
    public BaseResult<Object> verifyTakeStockStatus(@PathVariable("warehouseId") Long warehouseId,
                                                    @RequestBody List<Long> ids) {
        return takeStockPlanService.verifyTakeStockStatus(warehouseId, ids);
    }

}
