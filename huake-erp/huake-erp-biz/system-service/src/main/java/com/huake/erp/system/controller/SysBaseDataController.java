package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.BDCommonGroup;
import com.huake.erp.model.base.validation.BDCurrencyGroup;
import com.huake.erp.model.base.validation.BDPortGroup;
import com.huake.erp.model.base.validation.BDTaxRateGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysBaseDataVo;
import com.huake.erp.model.system.vo.req.SysPortBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.system.service.SysBaseDataService;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 基础资料管理(MBaseData)表控制层
 *
 * @author kimi
 * @since 2022-12-21
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "baseData")
@Api(tags = "基础资料管理")
public class SysBaseDataController {
    /**
     * 服务对象
     */
    @Resource
    private SysBaseDataService sysBaseDataService;


    /**
     * 基础资料新增-通用
     *
     * @param baseDataVo 基础资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/common")
    @ApiOperation(value = "基础资料新增-通用", notes = "baseDataVo")
    @SysLog(value = "基础资料新增-通用", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertCommon(
            @Validated({BDCommonGroup.class}) @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.insertBaseData(baseDataVo);

    }

    /**
     * 基础资料新增-币别
     *
     * @param baseDataVo 基础资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/currency")
    @ApiOperation(value = "基础资料新增-币别", notes = "baseDataVo")
    @SysLog(value = "基础资料新增-币别", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertCurrency(
            @Validated({BDCommonGroup.class, BDCurrencyGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.insertBaseData(baseDataVo);
    }

    /**
     * 基础资料新增-税率
     *
     * @param baseDataVo 基础资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/taxRate")
    @ApiOperation(value = "基础资料新增-税率", notes = "baseDataVo")
    @SysLog(value = "基础资料新增-税率", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertTaxRate(@Validated({BDTaxRateGroup.class})
                                             @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.insertBaseData(baseDataVo);
    }

    /**
     * 基础资料新增-港口
     *
     * @param baseDataVo 基础资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/port")
    @ApiOperation(value = "基础资料新增-港口", notes = "baseDataVo")
    @SysLog(value = "基础资料新增-港口", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertPort(
            @Validated({BDPortGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.insertBaseData(baseDataVo);
    }

    /**
     * 基础资料-修改-通用
     *
     * @param baseDataVo 基础资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/common")
    @ApiOperation(value = "基础资料-修改-通用", notes = "baseDataVo")
    @SysLog(value = "基础资料修改-通用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateCommon(
            @Validated({UpdateGroup.class, BDCommonGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.updateBaseData(baseDataVo);
    }

    /**
     * 基础资料-修改-币别
     *
     * @param baseDataVo 基础资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/currency")
    @ApiOperation(value = "基础资料-修改-币别", notes = "baseDataVo")
    @SysLog(value = "基础资料修改-币别", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateCurrency(
            @Validated({UpdateGroup.class, BDCommonGroup.class,
                    BDCurrencyGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.updateBaseData(baseDataVo);
    }

    /**
     * 基础资料修改-税率
     *
     * @param baseDataVo 基础资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/taxRate")
    @ApiOperation(value = "基础资料修改-税率", notes = "baseDataVo")
    @SysLog(value = "基础资料修改-税率", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateTaxRate(
            @Validated({UpdateGroup.class, BDTaxRateGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.updateBaseData(baseDataVo);
    }

    /**
     * 基础资料修改-港口
     *
     * @param baseDataVo 基础资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/port")
    @ApiOperation(value = "基础资料修改-港口", notes = "baseDataVo")
    @SysLog(value = "基础资料修改-港口", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updatePort(
            @Validated({UpdateGroup.class, BDPortGroup.class})
            @RequestBody SysBaseDataVo baseDataVo) {
        return sysBaseDataService.updateBaseData(baseDataVo);
    }

    /**
     * 查询单条基础资料
     *
     * @param id 主键
     * @return 查询结果
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询单条基础资料", notes = "id")
    public BaseResult<SysBaseDataPageVo> getBaseDataById(
            @PathVariable("id") Long id) {
        return sysBaseDataService.getBaseDataById(id);
    }

    /**
     * 查询基础资料列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "查询基础资料列表", notes = "baseDataList")
    public BaseResult<List<SysBaseDataPageVo>> getBaseDataList(
            @Valid @RequestBody SysBaseDataReqVo baseDataReqVo) {
        return sysBaseDataService.getBaseDataList(baseDataReqVo);
    }

    /**
     * 查询基础资料列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "port/page")
    @ApiOperation(value = "查询港口信息", notes = "getPageBaseDataForOrder")
    public BaseResult<Page<SysBaseDataPageVo>> getPageBaseDataForOrder(@Valid @RequestBody SysPortBaseDataReqVo baseDataReqVo) {
        return sysBaseDataService.getPageBaseDataForOrder(baseDataReqVo);
    }


    /**
     * 查询基础资料分页列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询基础资料分页列表", notes = "baseDataList")
    public BaseResult<Page<SysBaseDataPageVo>> getBaseDataPage(
            @Valid @RequestBody SysBaseDataReqVo baseDataReqVo) {
        return sysBaseDataService.getBaseDataPage(baseDataReqVo);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除基础资料", notes = "idList")
    @SysLog(value = "批量删除基础资料", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return sysBaseDataService.delete(idList);
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 主键集合及启用禁用状态
     * @return 是否成功
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "批量启用禁用基础资料", notes = "idList")
    @SysLog(value = "批量启用禁用基础资料", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@RequestBody EnableOrDisableReqVo reqVo) {
        return sysBaseDataService.enableOrDisable(reqVo);
    }

}

