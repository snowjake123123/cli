package com.huake.erp.workflow.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVoV2;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.workflow.entity.PcsReBizEvent;
import com.huake.erp.model.workflow.enums.PcsBizEventEnum;
import com.huake.erp.workflow.service.PcsReBizEventService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-06
 */
@RestController
@Api(tags = "流程事件管理V2.0")
@RequestMapping(ApiUrlConstant.WORKFLOW + "v2/re/biz_event")
public class PcsReBizEventV2Controller {

    @Resource
    private PcsReBizEventService pcsReBizEventService;

    /**
     * 新增
     *
     * @param pcsReBizEvent 配置对象
     * @return 结果
     */
    @PostMapping
    @ApiOperation(value = "新增", notes = "pcsReBizEvent")
    public BaseResult<Integer> insert(@RequestBody @Valid PcsReBizEvent pcsReBizEvent) {
        return pcsReBizEventService.insert(pcsReBizEvent);
    }

    /**
     * 修改
     *
     * @param pcsReBizEvent 配置对象
     * @return 结果
     */
    @PutMapping
    @ApiOperation(value = "修改", notes = "pcsReBizEvent")
    public BaseResult<Integer> update(@RequestBody @Valid PcsReBizEvent pcsReBizEvent) {
        return pcsReBizEventService.update(pcsReBizEvent);
    }

    /**
     * 查询详情
     *
     * @param id ID
     * @return 详情
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询详情", notes = "id")
    public BaseResult<PcsReBizEvent> detail(@PathVariable("id") Long id) {
        return pcsReBizEventService.getDetail(id);
    }

    /**
     * 分页查询单据的所有事件
     *
     * @param billId 单据ID
     * @param pageVO 分页参数
     * @return 分页结果
     */
    @GetMapping("{billId}")
    @ApiOperation(value = "分页查询所有事件", notes = "billId")
    public BaseResult<Page<PcsReBizEvent>> list(@PathVariable("billId") Long billId, PageVO pageVO) {
        return pcsReBizEventService.getListV2(billId, pageVO);
    }

    /**
     * 查询触发器
     *
     * @param billId 单据ID
     * @return 结果
     */
    @GetMapping("trigger/{billId}")
    @ApiOperation(value = "查询触发器", notes = "billId")
    public BaseResult<List<PcsReBizEvent>> triggers(@PathVariable("billId") Long billId) {
        return pcsReBizEventService.getEnabledListV2(billId, PcsBizEventEnum.TRIGGER);
    }

    /**
     * 查询拦截器
     *
     * @param billId 单据ID
     * @return 结果
     */
    @GetMapping("interceptor/{billId}")
    @ApiOperation(value = "查询拦截器", notes = "billId")
    public BaseResult<List<PcsReBizEvent>> interceptors(@PathVariable("billId") Long billId) {
        return pcsReBizEventService.getEnabledListV2(billId, PcsBizEventEnum.INTERCEPTOR);
    }

    /**
     * 启用/禁用
     *
     * @param reqVoV2 入参
     * @return 结果
     */
    @PutMapping("switch")
    @ApiOperation(value = "启用/禁用", notes = "reqVoV2")
    public BaseResult<Integer> enableOrDisable(@RequestBody EnableOrDisableReqVoV2 reqVoV2) {
        return pcsReBizEventService.enableOrDisable(reqVoV2);
    }

    /**
     * 删除
     *
     * @param idList ID集合
     * @return 结果
     */
    @DeleteMapping
    @ApiOperation(value = "删除", notes = "idList")
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return pcsReBizEventService.delete(idList);
    }
}
