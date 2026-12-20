package com.huake.erp.crm.controller.agent;

import com.huake.erp.common.config.agent.AgentAudit;
import com.huake.erp.common.config.agent.AgentPermission;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.common.config.agent.AgentWriteExecutor;
import com.huake.erp.crm.service.agent.AgentCustomerService;
import com.huake.erp.crm.vo.agent.AgentContactCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentContactRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerDetailRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerListRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerOverviewRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerPageReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerPoolListRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerSearchReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerSearchRespVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpOptionReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpPageReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpRespVo;
import com.huake.erp.crm.vo.agent.AgentOptionRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentIdReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import javax.annotation.Resource;

/**
 * AI Agent 客户接口（仅 API 令牌访问，网关 /api/agent/crm/customer/**）
 *
 * <p>权限码沿用 ERP 菜单/按钮权限；数据范围按对应 ERP 页面（MenuKey）计算。写接口一律经 AgentWriteExecutor 预览确认。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("agent/crm/customer")
@Api(tags = "AI Agent-客户")
public class AgentCustomerController {

    @Resource
    private AgentCustomerService customerService;

    @Resource
    private AgentWriteExecutor writeExecutor;

    /**
     * 我的/团队客户列表
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("page")
    @ApiOperation("客户列表")
    @AgentAudit(action = "customer.page", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.LIST)
    @AgentPermission(anyOf = {"crm:private:all"})
    public BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> page(@RequestBody AgentCustomerPageReqVo reqVo) {
        return customerService.page(reqVo);
    }

    /**
     * 公海客户列表
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("pool/page")
    @ApiOperation("公海客户列表")
    @AgentAudit(action = "customer.pool.page", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.LIST)
    @AgentPermission(anyOf = {"crm:openPool:list"})
    public BaseResult<AgentPageRespVo<AgentCustomerPoolListRespVo>> poolPage(@RequestBody AgentPageReqVo reqVo) {
        return customerService.poolPage(reqVo);
    }

    /**
     * 团队客户 + 公海检索
     *
     * @param reqVo 关键字
     * @return 合并结果
     */
    @PostMapping("search")
    @ApiOperation("客户检索")
    @AgentAudit(action = "customer.search", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.LIST)
    @AgentPermission(anyOf = {"crm:private:all", "crm:openPool:list"}, menu = {"crm:private:all"})
    public BaseResult<AgentCustomerSearchRespVo> search(@RequestBody AgentCustomerSearchReqVo reqVo) {
        return customerService.search(reqVo);
    }

    /**
     * 客户详情
     *
     * @param reqVo 客户 ID
     * @return 详情
     */
    @PostMapping("detail")
    @ApiOperation("客户详情")
    @AgentAudit(action = "customer.detail", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.DETAIL)
    @AgentPermission(anyOf = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal", "crm:openPool:list", "crm:customerPool:list",
            "crm:blackList:list"}, menu = {"crm:private:all"})
    public BaseResult<AgentCustomerDetailRespVo> detail(@Validated @RequestBody AgentIdReqVo reqVo) {
        return customerService.detail(reqVo.getId());
    }

    /**
     * 客户全景
     *
     * @param reqVo 客户 ID
     * @return 全景
     */
    @PostMapping("overview")
    @ApiOperation("客户全景")
    @AgentAudit(action = "customer.overview", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.DETAIL)
    @AgentPermission(anyOf = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal", "crm:openPool:list", "crm:customerPool:list",
            "crm:blackList:list"}, menu = {"crm:private:all"})
    public BaseResult<AgentCustomerOverviewRespVo> overview(@Validated @RequestBody AgentIdReqVo reqVo) {
        return customerService.overview(reqVo.getId());
    }

    /**
     * 客户联系人
     *
     * @param reqVo 客户 ID
     * @return 联系人
     */
    @PostMapping("contacts")
    @ApiOperation("客户联系人")
    @AgentAudit(action = "customer.contacts", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.DETAIL)
    @AgentPermission(anyOf = {"crm:private:all:contact:information", "crm:openPool:contact:information",
            "crm:customerPool:contact:information", "crm:blackList:contact:information"}, menu = {"crm:private:all"})
    public BaseResult<List<AgentContactRespVo>> contacts(@Validated @RequestBody AgentIdReqVo reqVo) {
        return customerService.contactList(reqVo.getId());
    }

    /**
     * 跟进记录
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("followups")
    @ApiOperation("跟进记录")
    @AgentAudit(action = "customer.followups", targetType = "CUSTOMER")
    @AgentRiskMeter(AgentRiskMeter.Metric.DETAIL)
    @AgentPermission(anyOf = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal", "crm:openPool:list", "crm:customerPool:list",
            "crm:blackList:list"}, menu = {"crm:private:all"})
    public BaseResult<AgentPageRespVo<AgentFollowUpRespVo>> followUps(@Validated @RequestBody AgentFollowUpPageReqVo reqVo) {
        return customerService.followUps(reqVo);
    }

    /**
     * 联系记录选项（跟进方式、联系方式）
     *
     * @param reqVo 跟进方式
     * @return 选项
     */
    @PostMapping("followup/options")
    @ApiOperation("联系记录选项")
    @AgentAudit(action = "customer.followup.options", targetType = "CUSTOMER")
    @AgentPermission(anyOf = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal"})
    public BaseResult<Map<String, List<AgentOptionRespVo>>> followUpOptions(@RequestBody AgentFollowUpOptionReqVo reqVo) {
        return BaseResult.ofSuccess(customerService.followUpOptions(reqVo.getFollowUpModeId()));
    }

    /**
     * 新建客户（预览—确认）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("create")
    @ApiOperation("新建客户")
    @AgentAudit(action = "customer.create", targetType = "CUSTOMER")
    @AgentPermission(anyOf = {"crm:private:all:add", "crm:private:follow:add", "crm:private:unsettled:add",
            "crm:private:importance:add", "crm:private:deal:add"}, menu = {"crm:private:all"})
    public BaseResult<?> create(@Validated @RequestBody AgentCustomerCreateReqVo reqVo) {
        return writeExecutor.execute("customer.create", reqVo,
                () -> customerService.previewCreate(reqVo), () -> customerService.create(reqVo));
    }

    /**
     * 新增联系人（预览—确认）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("contact/create")
    @ApiOperation("新增联系人")
    @AgentAudit(action = "customer.contact.create", targetType = "CUSTOMER")
    @AgentPermission(anyOf = {"crm:private:all:contact:information"}, menu = {"crm:private:all"})
    public BaseResult<?> createContact(@Validated @RequestBody AgentContactCreateReqVo reqVo) {
        return writeExecutor.execute("customer.contact.create", reqVo,
                () -> customerService.previewContact(reqVo), () -> customerService.createContact(reqVo));
    }

    /**
     * 新增联系记录（预览—确认）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("followup/create")
    @ApiOperation("新增联系记录")
    @AgentAudit(action = "customer.followup.create", targetType = "CUSTOMER")
    @AgentPermission(anyOf = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal"}, menu = {"crm:private:all"})
    public BaseResult<?> createFollowUp(@Validated @RequestBody AgentFollowUpCreateReqVo reqVo) {
        return writeExecutor.execute("customer.followup.create", reqVo,
                () -> customerService.previewFollowUp(reqVo), () -> customerService.createFollowUp(reqVo));
    }
}
