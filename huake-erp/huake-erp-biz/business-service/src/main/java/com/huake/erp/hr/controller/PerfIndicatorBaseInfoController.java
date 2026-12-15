package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.PerfIndicatorBaseInfoService;
import com.huake.erp.hr.vo.req.PerfIndicatorBaseInfoPageReqVo;
import com.huake.erp.hr.vo.req.PerfIndicatorBaseInfoUpsertReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorBaseInfoDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorBaseInfoPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 绩效指标基本信息 服务类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Api(tags = "绩效指标控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "/perf/indicator")
public class PerfIndicatorBaseInfoController {

    @Resource
    private PerfIndicatorBaseInfoService perfIndicatorBaseInfoService;

    /**
     * 分页查询
     *
     * @param reqVo 请求参数
     * @return 分页结果
     */
    @PostMapping("/page")
    @ApiOperation("获取考核规则分页查询")
    public BaseResult<Page<PerfIndicatorBaseInfoPageRespVo>> page(@RequestBody PerfIndicatorBaseInfoPageReqVo reqVo) {
        return perfIndicatorBaseInfoService.page(reqVo);
    }

    /**
     * 新增考核规则
     *
     * @param reqVo 请求参数
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation("新增考核规则")
    @SysLog(value = "新增考核规则", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> add(@Validated @RequestBody PerfIndicatorBaseInfoUpsertReqVo reqVo) {
        return perfIndicatorBaseInfoService.add(reqVo);
    }

    /**
     * 获取指标规则信息
     *
     * @param indicatorId 指标id
     * @return 指标规则信息
     */
    @GetMapping("/detail/{indicatorId}")
    @ApiOperation("根据id获取详情")
    public BaseResult<PerfIndicatorBaseInfoDetailRespVo> detail(@PathVariable Long indicatorId) {
        return perfIndicatorBaseInfoService.detail(indicatorId);
    }

    /**
     * 修改指标信息
     *
     * @param reqVo 请求参数
     * @return 修改结果
     */
    @PostMapping("/edit")
    @ApiOperation("修改考核规则")
    @SysLog(value = "修改考核规则", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> edit(@Validated @RequestBody PerfIndicatorBaseInfoUpsertReqVo reqVo) {
        return perfIndicatorBaseInfoService.edit(reqVo);
    }

    /**
     * 删除指标信息
     *
     * @param idList id集合
     * @return 删除结果
     */
    @PostMapping("/delete")
    @ApiOperation("删除考核规则")
    @SysLog(value = "删除考核规则", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> idList) {
        return perfIndicatorBaseInfoService.delete(idList);
    }

    /**
     * 指标启用|停用
     *
     * @return int
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "指标|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "指标启用|停用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return perfIndicatorBaseInfoService.enableOrDisable(reqVo);
    }

}
