package com.huake.erp.risk.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.vo.req.RiskCancelReqVo;
import com.huake.erp.risk.model.vo.req.RiskEventReqVo;
import com.huake.erp.risk.model.vo.req.RiskUnlockReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.risk.model.vo.resp.RiskEventRespVo;
import com.huake.erp.risk.service.RiskCheckService;
import com.huake.erp.risk.service.RiskEventService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.Map;

/**
 * 风控-风控事件与解锁控制层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/event")
@Api(tags = "数据泄露风控-风控事件")
public class RiskEventController {

    @Resource
    private RiskEventService riskEventService;

    @Resource
    private RiskCheckService riskCheckService;

    /**
     * 分页查询风控事件
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询风控事件", notes = "pageNum|pageSize|keyword|moduleId|status|notifyStatus|challengeType|时间区间")
    public BaseResult<Page<RiskEventRespVo>> page(@RequestBody RiskEventReqVo reqVo) {
        return riskEventService.pageEvent(reqVo);
    }

    /**
     * 事件字段去重值列表（姓名/所属部门/受控模块动态漏斗选项，分页+关键字）
     *
     * @param field    userName-姓名 deptName-所属部门 moduleName-受控模块
     * @param keyword  关键字模糊过滤
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return records-值列表 total-总数
     */
    @GetMapping("filterOptions")
    @ApiOperation(value = "事件字段去重值列表", notes = "field=userName/deptName/moduleName")
    public BaseResult<Map<String, Object>> filterOptions(@RequestParam("field") String field,
                                                         @RequestParam(value = "keyword", required = false) String keyword,
                                                         @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                                         @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return riskEventService.filterOptions(field, keyword, pageNum, pageSize);
    }

    /**
     * 查询风控事件详情（含解锁记录）
     *
     * @param eventId 事件ID
     * @return 详情
     */
    @GetMapping("detail/{eventId}")
    @ApiOperation(value = "查询风控事件详情", notes = "eventId")
    public BaseResult<RiskEventRespVo> detail(@PathVariable("eventId") Long eventId) {
        return riskEventService.detail(eventId);
    }

    /**
     * 模块级临时解锁
     *
     * @param reqVo 解锁参数
     * @return 影响行数
     */
    @PostMapping("unlock")
    @ApiOperation(value = "模块级解锁", notes = "eventId|unlockDuration(NONE-无安全期)|reason(必填，最多200字)")
    public BaseResult<Integer> unlock(@Valid @RequestBody RiskUnlockReqVo reqVo) {
        return riskEventService.unlock(reqVo);
    }

    /**
     * 管理员主动取消事件（撤销拦截态，事件留痕）
     * <p>仅 BLOCKED 状态可取消；取消后清除 Redis 拦截状态与当日计数，事件置为 CANCELLED</p>
     *
     * @param reqVo eventId + reason
     * @return 影响行数
     */
    @PostMapping("cancel")
    @ApiOperation(value = "取消事件", notes = "eventId|reason(10-200字)")
    public BaseResult<Integer> cancel(@Valid @RequestBody RiskCancelReqVo reqVo) {
        return riskEventService.cancelEvent(reqVo.getEventId(), reqVo.getReason());
    }

    /**
     * 当前用户在指定路径下的风控状态自查
     * <p>供前端在进入详情页前预取剩余浏览量提示，不产生计数</p>
     *
     * @param path 请求路径
     * @return 判定结果
     */
    @GetMapping("selfCheck")
    @ApiOperation(value = "风控状态自查", notes = "path")
    public BaseResult<RiskCheckResultVo> selfCheck(@RequestParam("path") String path) {
        return BaseResult.ofSuccess(riskCheckService.preview(path));
    }

}
