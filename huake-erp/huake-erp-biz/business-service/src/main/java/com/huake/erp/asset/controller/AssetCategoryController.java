package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetCategoryService;
import com.huake.erp.asset.vo.req.AssetCategoryPageVo;
import com.huake.erp.asset.vo.req.AssetCategoryQueryVo;
import com.huake.erp.asset.vo.req.AssetCategoryReqVo;
import com.huake.erp.asset.vo.req.AssetCategoryTreeVo;
import com.huake.erp.asset.vo.resp.AssetCategoryResp;
import com.huake.erp.asset.vo.resp.AssetCategoryTreeResp;
import com.huake.erp.asset.vo.resp.AssetCategoryVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.user.vo.req.CommonDataVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.groups.Default;
import java.util.List;
import java.util.Objects;

/**
 * 资产分类 控制层
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@RestController
@Api(tags = "资产分类")
@RequestMapping(ApiUrlConstant.ASSET + "category")
public class AssetCategoryController {

    @Resource
    private AssetCategoryService assetCategoryService;

    /**
     * 资产分类树状列表
     *
     * @param settingUp 未分组可见性，走 query（同产品分类口径）
     * @param treeVo    未分组可见性，走 JSON body（同本模块 1.2 分页口径），两种传法都认、body 优先；
     *                  取值见 CategoryVisibleStateEnum：0-不显示未分组，1-未分组下有数据才显示，2/不传-恒显示，
     *                  不再表示启用/停用过滤
     * @return 树根集合
     */
    @ApiOperation("资产分类树状列表")
    @PostMapping("tree")
    public BaseResult<List<AssetCategoryTreeResp>> getCategoryTree(
            @RequestParam(value = "settingUp", required = false) Integer settingUp,
            @RequestBody(required = false) AssetCategoryTreeVo treeVo) {
        Integer bodySettingUp = Objects.isNull(treeVo) ? null : treeVo.getSettingUp();
        return assetCategoryService.getCategoryTree(Objects.nonNull(bodySettingUp) ? bodySettingUp : settingUp);
    }

    /**
     * 资产分类分页（设置弹窗右侧列表）
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产分类分页")
    @PostMapping("page")
    public BaseResult<Page<AssetCategoryResp>> getCategoryPage(@RequestBody AssetCategoryPageVo pageVo) {
        return assetCategoryService.getCategoryPage(pageVo);
    }

    /**
     * 资产分类子级下拉
     *
     * @param queryVo 入参
     * @return 直接子级
     */
    @ApiOperation("资产分类子级下拉")
    @PostMapping("subclass/list")
    public BaseResult<List<AssetCategoryVo>> getSubCategoryList(@RequestBody AssetCategoryQueryVo queryVo) {
        return assetCategoryService.getSubCategoryList(queryVo);
    }

    /**
     * 资产分类详情（含授权回显）
     *
     * @param categoryId 分类id
     * @return 详情
     */
    @ApiOperation("资产分类详情")
    @GetMapping("{categoryId}")
    public BaseResult<AssetCategoryResp> getCategoryDetail(@PathVariable("categoryId") Long categoryId) {
        return assetCategoryService.getCategoryDetail(categoryId);
    }

    /**
     * 新增资产分类
     *
     * @param reqVo 入参
     * @return 新增条数
     */
    @ApiOperation("新增资产分类")
    @PostMapping("insert")
    @SysLog(value = "新增资产分类", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertCategory(@RequestBody @Validated AssetCategoryReqVo reqVo) {
        return assetCategoryService.insertCategory(reqVo);
    }

    /**
     * 修改资产分类
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产分类")
    @PostMapping("update")
    @SysLog(value = "修改资产分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateCategory(@RequestBody @Validated({Default.class, UpdateGroup.class}) AssetCategoryReqVo reqVo) {
        return assetCategoryService.updateCategory(reqVo);
    }

    /**
     * 删除资产分类前置校验（存在下级或整棵子树被引用时返回对应错误码，前端据此提示）
     *
     * @param categoryIdList 分类id集合
     * @return 校验结果
     */
    @ApiOperation("删除资产分类前置校验")
    @PostMapping("delete/check")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> categoryIdList) {
        return assetCategoryService.checkDelete(categoryIdList);
    }

    /**
     * 删除资产分类
     *
     * @param categoryIdList 分类id集合
     * @return 删除条数
     */
    @ApiOperation("删除资产分类")
    @PostMapping("delete")
    @SysLog(value = "删除资产分类", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteCategory(@RequestBody List<Long> categoryIdList) {
        return assetCategoryService.deleteCategory(categoryIdList);
    }

    /**
     * 启用/停用资产分类（停用自动级联全部下级，确认弹窗由前端处理；
     * 本级或下级被子树内的资产业务单据引用时停用被阻断，前端直接展示返回的错误文案）
     *
     * @param reqVo 入参
     * @return 影响条数
     */
    @ApiOperation("启用/停用资产分类")
    @PostMapping("enableOrDisable")
    @SysLog(value = "启用/停用资产分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@RequestBody @Validated EnableOrDisableReqVo reqVo) {
        return assetCategoryService.enableOrDisable(reqVo);
    }

    /**
     * 资产分类拖拽排序
     *
     * @param sortList 整棵受影响子树
     * @return 操作结果
     */
    @ApiOperation("资产分类排序")
    @PostMapping("sort")
    @SysLog(value = "资产分类排序", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sort(@RequestBody @Validated List<CommonDataVo> sortList) {
        return assetCategoryService.sort(sortList);
    }

    /**
     * 分类授权前置校验（保存授权前先调，失败信息即提示文案）
     *
     * @param reqVo 入参
     * @return 校验结果
     */
    @ApiOperation("资产分类-校验权限")
    @PostMapping("verify_auth")
    public BaseResult<Object> verifyAuth(@RequestBody @Validated AssetCategoryReqVo reqVo) {
        return assetCategoryService.verifyAuth(reqVo);
    }

    /**
     * 授权弹窗下拉的员工与部门
     *
     * @param ids 分类id集合
     * @return 权限集合
     */
    @ApiOperation("资产分类-下拉列表响应集合")
    @PostMapping("drop_down")
    public BaseResult<DocCategoryAuthRespVo> dropDownList(@RequestBody List<Long> ids) {
        return assetCategoryService.dropDownList(ids);
    }
}
