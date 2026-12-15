package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetStandardItemService;
import com.huake.erp.asset.vo.req.AssetStandardItemPageVo;
import com.huake.erp.asset.vo.req.AssetStandardItemQueryVo;
import com.huake.erp.asset.vo.req.AssetStandardItemReqVo;
import com.huake.erp.asset.vo.resp.AssetStandardItemResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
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
import javax.validation.groups.Default;
import java.util.List;

/**
 * 资产标准规格物品 控制层
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@RestController
@Api(tags = "资产标准规格物品")
@RequestMapping(ApiUrlConstant.ASSET + "standardItem")
public class AssetStandardItemController {

    @Resource
    private AssetStandardItemService assetStandardItemService;

    /**
     * 标准规格物品分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("标准规格物品分页")
    @PostMapping("page")
    public BaseResult<Page<AssetStandardItemResp>> getStandardItemPage(@RequestBody AssetStandardItemPageVo pageVo) {
        return assetStandardItemService.getStandardItemPage(pageVo);
    }

    /**
     * 标准规格物品放大镜（只返回启用项，最多 50 条）
     *
     * @param queryVo 入参
     * @return 启用项集合
     */
    @ApiOperation("标准规格物品放大镜")
    @PostMapping("list")
    public BaseResult<List<AssetStandardItemResp>> listStandardItems(@RequestBody AssetStandardItemQueryVo queryVo) {
        return assetStandardItemService.listStandardItems(queryVo);
    }

    /**
     * 标准规格物品详情
     *
     * @param standardItemId 主键
     * @return 详情
     */
    @ApiOperation("标准规格物品详情")
    @GetMapping("{standardItemId}")
    public BaseResult<AssetStandardItemResp> getStandardItemDetail(@PathVariable("standardItemId") Long standardItemId) {
        return assetStandardItemService.getStandardItemDetail(standardItemId);
    }

    /**
     * 新增标准规格物品
     *
     * @param reqVo 入参
     * @return 新增条数
     */
    @ApiOperation("新增标准规格物品")
    @PostMapping("insert")
    @SysLog(value = "新增标准规格物品", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertStandardItem(@RequestBody @Validated AssetStandardItemReqVo reqVo) {
        return assetStandardItemService.insertStandardItem(reqVo);
    }

    /**
     * 修改标准规格物品
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改标准规格物品")
    @PostMapping("update")
    @SysLog(value = "修改标准规格物品", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateStandardItem(
            @RequestBody @Validated({Default.class, UpdateGroup.class}) AssetStandardItemReqVo reqVo) {
        return assetStandardItemService.updateStandardItem(reqVo);
    }

    /**
     * 删除标准规格物品（被资产档案引用则阻止）
     *
     * @param standardItemIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除标准规格物品")
    @PostMapping("delete")
    @SysLog(value = "删除标准规格物品", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteStandardItem(@RequestBody List<Long> standardItemIdList) {
        return assetStandardItemService.deleteStandardItem(standardItemIdList);
    }

    /**
     * 启用/停用标准规格物品
     *
     * @param reqVo 入参
     * @return 影响条数
     */
    @ApiOperation("启用/停用标准规格物品")
    @PostMapping("enableOrDisable")
    @SysLog(value = "启用/停用标准规格物品", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@RequestBody @Validated EnableOrDisableReqVo reqVo) {
        return assetStandardItemService.enableOrDisable(reqVo);
    }
}
