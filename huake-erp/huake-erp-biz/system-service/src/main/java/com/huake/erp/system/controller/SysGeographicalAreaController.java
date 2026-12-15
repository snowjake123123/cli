package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.vo.req.SysCommonSelVo;
import com.huake.erp.model.system.vo.req.SysGeographicalAreaReqVo;
import com.huake.erp.model.system.vo.resp.SysCountryTimeZoneVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaChineseStatesVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaDetailVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaTreeVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaVo;
import com.huake.erp.system.service.SysGeographicalAreaService;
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
import javax.validation.Valid;
import java.util.Collections;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-01-04
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "area")
@Api(tags = "国家地区")
public class SysGeographicalAreaController {

    @Resource
    private SysGeographicalAreaService areaService;

    /**
     * 地理区域
     *
     * @return 地理区域树状结构
     */
    @PostMapping("/tree")
    @ApiOperation("地理区域")
    public BaseResult<List<SysGeographicalAreaTreeVo>> treeList() {
        return BaseResult.ofSuccess(areaService.treeList());
    }

    /**
     * 国家地区分页查询
     *
     * @param areaReqVo 查询条件
     * @return Page
     */
    @PostMapping("/list")
    @ApiOperation("国家地区列表")
    public BaseResult<Page<SysGeographicalAreaVo>> areaList(@Valid @RequestBody SysGeographicalAreaReqVo areaReqVo) {
        return BaseResult.ofSuccess(areaService.areaList(areaReqVo));
    }

    /**
     * 根据id获取城市信息
     *
     * @param id 城市id
     * @return 城市信息
     */
    @ApiOperation("根据城市id获取城市信息")
    @GetMapping("{id}")
    public BaseResult<SysGeographicalAreaDetailVo> areaDetail(@PathVariable("id") Long id) {
        return areaService.areaDetail(id);
    }

    /**
     * 中国的国家地区
     *
     * @return 中国的国家地区
     */
    @ApiOperation("中国的国家地区")
    @PostMapping("/chineseStates")
    public BaseResult<SysGeographicalAreaChineseStatesVo> chineseStates() {
        return areaService.chineseStates();
    }

    /**
     * 区域下拉列表
     *
     * @return 区域下拉列表
     */
    @PostMapping("/continents")
    @ApiOperation("区域下拉列表")
    public BaseResult<List<DownInfoListVo>> continents() {
        return BaseResult.ofSuccess(areaService.getAllContinents());
    }

    /**
     * 国家下拉列表
     *
     * @param id      区域id
     * @param keyword 模糊搜索
     * @return 国家下拉列表
     */
    @PostMapping("/countries")
    @ApiOperation("国家下拉列表")
    public BaseResult<List<DownListVo>> countries(@RequestParam(value = "id") Long id, @RequestParam(value = "keyword",
            required = false, defaultValue = "") String keyword) {
        return areaService.countries(id, keyword);
    }

    /**
     * 客户档案获取所有国家信息
     *
     * @return 所有国家信息
     */
    @PostMapping("/all/country")
    @ApiOperation("客户档案-国家下拉列表")
    public BaseResult<List<SysGeographicalCountry>> allCountry() {
        return BaseResult.ofSuccess(areaService.allCountry());
    }


    /**
     * 获取所有国家信息 单据中使用(最开始写的 只需要获取国家id以及国家名称即可)
     *
     * @param keyword 搜索条件
     * @return 搜索到的国家信息
     */
    @GetMapping("/all/countries")
    @ApiOperation("获取所有国家数据")
    public BaseResult<List<DownInfoListVo>> getAllCountries(@RequestParam(value = "keyword",
            required = false, defaultValue = "") String keyword) {
        return areaService.getAllCountries(keyword);
    }

    /**
     * 省州下拉列表
     *
     * @param id 国家id
     * @return 省州下拉列表
     */
    @PostMapping("/states")
    @ApiOperation("省州下拉列表")
    public BaseResult<List<DownInfoListVo>> states(@RequestParam(value = "id", required = false) Long id,
                                                   @RequestParam(value = "keyword",
                                                           required = false, defaultValue = "") String keyword) {
        return areaService.states(id, keyword);
    }

    /**
     * 省州下拉列表
     *
     * @param id 国家id
     * @return 省州下拉列表
     */
    @PostMapping("/cities")
    @ApiOperation("省州下拉列表")
    public BaseResult<List<DownListVo>> cities(@RequestParam(value = "id", required = false) Long id,
                                               @RequestParam(value = "keyword",
                                                       required = false, defaultValue = "") String keyword) {
        return areaService.cities(id, keyword);
    }

    /**
     * 省州下拉分页
     *
     * @param reqVo
     * @return 省州下拉列表
     */
    @PostMapping("/cities/page")
    @ApiOperation("省州下拉分页")
    public BaseResult<Page<DownListVo>> citiesPage(@RequestBody SysCommonSelVo reqVo) {
        return areaService.citiesPage(reqVo);
    }

    /**
     * 当地时间
     *
     * @param id 城市id
     * @return 当地时间
     */
    @PostMapping("/localTime")
    @ApiOperation("当地时间")
    public BaseResult<String> localTime(@RequestParam(value = "id") Long id) {
        return areaService.localTime(id);
    }

    /**
     * 时区下拉列表
     *
     * @return 时区列表
     */
    @PostMapping("/time_zone")
    @ApiOperation("时区下拉列表")
    public BaseResult<List<DownListVo>> timeZone() {
        return areaService.timeZone();
    }

    /**
     * 根据单个国家 ID 获取国家时区信息
     *
     * @param countryId 国家 ID
     * @return 国家时区信息
     */
    @GetMapping("/country/time_zone/{countryId}")
    @ApiOperation("根据单个国家 ID 获取国家时区信息")
    public BaseResult<SysCountryTimeZoneVo> getSingleCountryTimeZone(@PathVariable("countryId") Long countryId) {
        List<SysCountryTimeZoneVo> countryTimeZoneVos = areaService.getCountryByIds(Collections.singletonList(countryId));
        if (countryTimeZoneVos == null || countryTimeZoneVos.isEmpty()) {
            return BaseResult.ofSuccess(null);
        }
        return BaseResult.ofSuccess(countryTimeZoneVos.get(0));
    }

    /**
     * 国家时区下拉列表
     *
     * @return 时区列表
     */
    @PostMapping("/county/time_zone")
    @ApiOperation("国家时区下拉列表")
    public BaseResult<List<SysCountryTimeZoneVo>> countryTimeZone() {
        return areaService.countryTimeZone();
    }


    /**
     * 新增数据
     *
     * @param area 实体
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation(value = "新增地理区域")
    @SysLog(value = "新增地理区域", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody SysGeographicalArea area) {
        return this.areaService.insert(area);
    }


    /**
     * 编辑地理区域
     *
     * @param area 对象
     * @return 编辑成功个个数
     */
    @PostMapping("/update")
    @ApiOperation(value = "编辑地理区域")
    @SysLog(value = "编辑地理区域", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody SysGeographicalArea area) {
        return this.areaService.update(area);
    }

    /**
     * 删除地理区域
     *
     * @param idList 地理区域 id集合
     * @return 删除个数
     */
    @PostMapping("/del")
    @ApiOperation(value = "删除地理区域")
    @SysLog(value = "新增地理区域", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return this.areaService.delete(idList);
    }

}
