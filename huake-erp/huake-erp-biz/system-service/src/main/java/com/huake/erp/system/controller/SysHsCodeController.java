package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.vo.req.SysHsCodeBatchUpdateVo;
import com.huake.erp.model.system.vo.req.SysHsCodeReqVo;
import com.huake.erp.system.service.SysHsCodeService;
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
 * 海关编码服务
 *
 * @author xiaokang
 * @since 2024-11-02
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "hs")
@Api(tags = "海关编码")
public class SysHsCodeController {

    @Resource
    private SysHsCodeService hsCodeService;

    /**
     * 分页查询海关编码
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页查询海关编码", notes = "pageNum|pageSize")
    public BaseResult<Page<SysHsCode>> queryByPage(@RequestBody SysHsCodeReqVo reqVo) {
        return BaseResult.ofSuccess(hsCodeService.queryByPage(reqVo));
    }

    /**
     * 查询海关编码列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "查询海关编码列表", notes = "brandList")
    public BaseResult<List<SysHsCode>> queryByList(@RequestBody SysHsCodeReqVo reqVo) {
        return BaseResult.ofSuccess(hsCodeService.queryByList(reqVo));
    }

    @PostMapping(value = "list/normal")
    @ApiOperation(value = "查询可用的海关编码列表", notes = "only keyword used")
    public BaseResult<List<SysHsCode>> queryNormalList(@RequestBody SysHsCodeReqVo reqVo) {
        return BaseResult.ofSuccess(hsCodeService.queryNormalList(reqVo));
    }

    /**
     * 查询海关编码详情
     *
     * @param hsId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{hsId}")
    @ApiOperation(value = "查询海关编码详情", notes = "hsId")
    public BaseResult<SysHsCode> queryById(@PathVariable("hsId") Long hsId) {
        return hsCodeService.queryById(hsId);
    }

    /**
     * 新增海关编码
     *
     * @param sysHsCode 实体
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增海关编码", notes = "sysHsCode")
    @SysLog(value = "新增海关编码", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Validated({InsertGroup.class}) @RequestBody SysHsCode sysHsCode) {
        return hsCodeService.insert(sysHsCode);
    }

    /**
     * 编辑海关编码
     *
     * @param sysHsCode 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "编辑海关编码", notes = "sysHsCode")
    @SysLog(value = "编辑海关编码", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody SysHsCode sysHsCode) {
        return hsCodeService.update(sysHsCode);
    }

    /**
     * 批量删除海关编码
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除海关编码", notes = "idList")
    @SysLog(value = "批量删除海关编码", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return hsCodeService.delete(idList);
    }

    /**
     * 过期海关编码
     *
     * @param hsId 操作id
     * @return 操作是否成功
     */
    @PostMapping(value = "expire/{hsId}")
    @ApiOperation(value = "过期海关编码", notes = "hsId")
    @SysLog(value = "过期海关编码", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> expire(@PathVariable("hsId") Long hsId) {
        return hsCodeService.expire(hsId);
    }

    /**
     * 批量修改海关编码
     *
     * @param updateVo 修改入参
     * @return 操作是否成功
     */
    @PostMapping(value = "batchUpdate")
    @ApiOperation(value = "批量修改海关编码")
    @SysLog(value = "批量修改海关编码", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> batchUpdate(@RequestBody SysHsCodeBatchUpdateVo updateVo) {
        return hsCodeService.batchUpdate(updateVo);
    }

}

