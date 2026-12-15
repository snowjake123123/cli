package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.model.system.vo.req.SysOrderClauseReqVo;
import com.huake.erp.model.system.vo.resp.SysOrderClausePageVo;
import com.huake.erp.system.service.SysOrderClauseService;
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
import java.util.List;

/**
 * 订单条款信息表(SysOrderClause)表控制层
 *
 * @author kimi
 * @since 2022-11-16
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "orderClause")
@Api(tags = "订单条款信息管理")
public class SysOrderClauseController {
    /**
     * 服务对象
     */
    @Resource
    private SysOrderClauseService sysOrderClauseService;

    /**
     * 提交审核
     *
     * @param orderClause 审核入参对象
     * @return 是否成功提交
     */
    @ApiOperation("提交审核")
    @PostMapping("/submit")
    @SysLog(value = "提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, InsertGroup.class})
                                     @RequestBody SysOrderClause orderClause) {
        return sysOrderClauseService.submit(orderClause);
    }

    /**
     * 取消提交审核
     *
     * @param id 审核入参对象
     * @return 是否成功提交
     */
    @ApiOperation("取消提交审核")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return sysOrderClauseService.countermandSubmit(id);
    }

    /**
     * 分页查询
     *
     * @param orderClauseReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "订单条款分页列表", notes = "pageNum|pageSize")
    public BaseResult<Page<SysOrderClausePageVo>> queryByPage(@RequestBody SysOrderClauseReqVo orderClauseReqVo) {
        return sysOrderClauseService.queryPage(orderClauseReqVo);
    }

    /**
     * 订单条款列表
     *
     * @param orderClauseReqVo 查询条件
     * @return #{@link SysOrderClausePageVo}
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "订单条款列表", notes = "pageNum|pageSize")
    public BaseResult<List<SysOrderClausePageVo>> getOrderClauseList(
            @RequestBody SysOrderClauseReqVo orderClauseReqVo) {
        return sysOrderClauseService.getOrderClauseList(orderClauseReqVo);
    }

    /**
     * 查询单条订单条款信息
     *
     * @param clauseId 订单条款id
     * @return #{@link SysOrderClausePageVo}
     */
    @GetMapping("detail/{clauseId}")
    @ApiOperation(value = "查询单条订单条款信息", notes = "clauseId")
    public BaseResult<SysOrderClausePageVo> getClauseById(@PathVariable("clauseId") Long clauseId) {
        return sysOrderClauseService.selectById(clauseId);
    }


    /**
     * 新增数据
     *
     * @param orderClause 实体
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增订单条款", notes = "orderClause")
    @SysLog(value = "新增订单条款", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Validated({InsertGroup.class}) @RequestBody SysOrderClause orderClause) {
        return sysOrderClauseService.insert(orderClause);
    }

    /**
     * 编辑数据
     *
     * @param orderClause 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改订单条款", notes = "sysOrderClause")
    @SysLog(value = "修改订单条款", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody SysOrderClause orderClause) {
        return sysOrderClauseService.update(orderClause);
    }

    /**
     * 删除数据
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除订单条款", notes = "idList")
    @SysLog(value = "批量删除订单条款", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return sysOrderClauseService.delete(idList);
    }

    /**
     * 启用和禁用
     *
     * @return 删除是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysOrderClauseService.enableOrDisable(reqVo);
    }


}

