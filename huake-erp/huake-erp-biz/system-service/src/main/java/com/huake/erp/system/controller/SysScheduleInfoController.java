package com.huake.erp.system.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.vo.req.CustomerSysScheduleReqVo;
import com.huake.erp.model.system.vo.req.SysScheduleMoveVo;
import com.huake.erp.model.system.vo.resp.CustomerSysScheduleVo;
import com.huake.erp.model.system.vo.resp.ScheduleDateVo;
import com.huake.erp.system.service.SysScheduleInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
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
import java.util.List;

/**
 * 日程信息(SysScheduleInfo)表控制层
 *
 * @author sunxk
 * @since 2023-03-17
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "schedule")
@Api(tags = "日程信息")
public class SysScheduleInfoController {

    @Resource
    private SysScheduleInfoService scheduleInfoService;


    /**
     * 我的日程视图 按周展示或按月展示
     *
     * @return #{@link SysScheduleInfo}
     */
    @GetMapping("view")
    @ApiOperation(value = "我的日程周|月视图")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "startDate", value = "开始日期", required = true, dataTypeClass = String.class),
            @ApiImplicitParam(name = "endDate", value = "结束日期", required = true, dataTypeClass = String.class)
    })
    public BaseResult<List<ScheduleDateVo>> getMySchedule(@RequestParam("startDate") String startDate,
                                                          @RequestParam("endDate") String endDate) {
        return this.scheduleInfoService.getMySchedule(DateUtil.parse(startDate, DatePattern.NORM_DATE_PATTERN),
                DateUtil.parse(endDate, DatePattern.NORM_DATE_PATTERN));
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @param executeId 可选执行实例 ID
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询详情")
    public BaseResult<SysScheduleInfo> queryById(@PathVariable("id") Long id,
                                                 @RequestParam(value = "executeId", required = false) Long executeId) {
        return this.scheduleInfoService.queryById(id, executeId);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @PostMapping("accept/{id}")
    @ApiOperation(value = "接受日程")
    public BaseResult<Object> accept(@PathVariable("id") Long id) {
        return this.scheduleInfoService.accept(id);
    }

    /**
     * 新增数据
     *
     * @param sysScheduleInfo 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增日程信息")
    @SysLog(value = "新增日程信息", logType = LogEnumType.INSERT)
    public BaseResult<SysScheduleInfo> add(
            @Validated({InsertGroup.class}) @RequestBody SysScheduleInfo sysScheduleInfo) {
        return this.scheduleInfoService.insert(sysScheduleInfo, SecurityUtil.getUser());
    }

    /**
     * 编辑数据
     *
     * @param sysScheduleInfo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑日程信息")
    @SysLog(value = "编辑日程信息", logType = LogEnumType.UPDATE)
    public BaseResult<SysScheduleInfo> edit(
            @Validated({UpdateGroup.class}) @RequestBody SysScheduleInfo sysScheduleInfo) {
        return this.scheduleInfoService.update(sysScheduleInfo);
    }

    @PostMapping(value = "move/edit")
    @ApiOperation(value = "编辑日程信息")
    @SysLog(value = "编辑日程信息", logType = LogEnumType.UPDATE)
    public BaseResult<SysScheduleInfo> moveEdit(
            @Validated({UpdateGroup.class}) @RequestBody SysScheduleMoveVo moveVo) {
        return this.scheduleInfoService.moveEdit(moveVo);
    }

    /**
     * 删除数据
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除日程信息")
    @SysLog(value = "删除日程信息", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return this.scheduleInfoService.batchDeleteByIds(ids);
    }

    /**
     * 获取提前提醒时间枚举
     *
     * @return #{@link DownListVo}
     */
    @GetMapping("remind/enum")
    @ApiOperation(value = "获取提前提醒时间枚举")
    public BaseResult<List<DownListVo>> getRemindTimeEnum() {
        return scheduleInfoService.getRemindTimeEnum();
    }


    /**
     * 客户日程分页查询 按数据权限过滤
     *
     * @return #{@link DownListVo}
     */
    @PostMapping("page/customer/sysSchedule")
    @ApiOperation(value = "客户日程分页查询 按数据权限过滤")
    public BaseResult<Page<CustomerSysScheduleVo>> getCustomerSysScheduleVo(@RequestBody CustomerSysScheduleReqVo pageVo) {
        return scheduleInfoService.getCustomerSysScheduleVo(pageVo);
    }

    /**
     * 日程记录数量
     *
     * @return #{@link DownListVo}
     */
    @PostMapping("page/schedule/count")
    @ApiOperation(value = "日程记录数量")
    public BaseResult<Long> getScheduleCount(@RequestBody CustomerSysScheduleReqVo pageVo) {
        return BaseResult.ofSuccess(scheduleInfoService.getScheduleCount(pageVo));
    }

}

