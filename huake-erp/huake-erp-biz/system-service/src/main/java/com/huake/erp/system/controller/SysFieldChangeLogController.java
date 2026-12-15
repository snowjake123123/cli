package com.huake.erp.system.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.FieldChangeLogQueryReqVo;
import com.huake.erp.model.system.vo.resp.FieldChangeLogTimelineRespVo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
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
 * 字段变更日志表(SysFieldChangeLog)控制层
 * 提供字段变更日志的查询接口，供前端查看变更历史
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "fieldChangeLog")
@Api(tags = "字段变更日志管理")
public class SysFieldChangeLogController {

    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    /**
     * 查询字段变更日志（支持分页和全部查询）
     *
     * @param reqVo 查询请求参数
     * @return 查询结果
     */
    @PostMapping("query")
    @ApiOperation(value = "查询字段变更日志", notes = "支持分页查询和全部查询，支持按字段过滤")
    public BaseResult<List<SysFieldChangeLog>> query(@Valid @RequestBody FieldChangeLogQueryReqVo reqVo) {
        return BaseResult.ofSuccess(fieldChangeLogService.query(reqVo));
    }

    /**
     * 查询字段变更日志时间线
     * 按年份分组展示，适合前端时间线展示组件
     *
     * @param reqVo 查询请求参数
     * @return 时间线数据
     */
    @PostMapping("timeline")
    @ApiOperation(value = "查询字段变更日志时间线", notes = "按年份分组，每个年份下按日期时间排序")
    public BaseResult<FieldChangeLogTimelineRespVo> queryTimeline(@Valid @RequestBody FieldChangeLogQueryReqVo reqVo) {
        FieldChangeLogTimelineRespVo timeline = fieldChangeLogService.queryTimeline(
                reqVo.getEntityName(), reqVo.getEntityId());
        return BaseResult.ofSuccess(timeline);
    }

    /**
     * 根据日志ID查询单条记录
     *
     * @param logId 日志ID
     * @return 查询结果
     */
    @GetMapping("detail/{logId}")
    @ApiOperation(value = "查询单条字段变更日志", notes = "根据日志ID查询详细信息")
    public BaseResult<SysFieldChangeLog> queryById(
            @ApiParam(value = "日志ID", required = true)
            @PathVariable Long logId) {

        SysFieldChangeLog log = fieldChangeLogService.getById(logId);
        return BaseResult.ofSuccess(log);
    }
}
