package com.huake.erp.agent.controller;

import com.huake.erp.agent.service.AgentMetaService;
import com.huake.erp.common.config.agent.AgentPermission;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentCapabilityRespVo;
import com.huake.erp.model.base.vo.agent.AgentDictItemRespVo;
import com.huake.erp.model.base.vo.agent.AgentDictReqVo;
import com.huake.erp.model.base.vo.agent.AgentFieldOptionRespVo;
import com.huake.erp.model.base.vo.agent.AgentFieldReqVo;
import com.huake.erp.model.base.vo.agent.AgentFieldRespVo;
import com.huake.erp.model.base.vo.agent.AgentVersionRespVo;
import com.huake.erp.model.base.vo.agent.AgentWhoamiRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import javax.annotation.Resource;

/**
 * AI Agent 元数据接口：身份、可用命令、字典、CLI 版本（网关 /api/agent/meta/**）
 *
 * <p>自检与元数据，不涉及业务数据，不写操作记录（限流在过滤器中照常计数）。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("agent/meta")
@Api(tags = "AI Agent-元数据")
public class AgentMetaController {

    @Resource
    private AgentMetaService metaService;

    /**
     * 当前身份（jiufire doctor 使用）
     *
     * @return 身份
     */
    @PostMapping("whoami")
    @ApiOperation("当前身份")
    @AgentPermission
    public BaseResult<AgentWhoamiRespVo> whoami() {
        return BaseResult.ofSuccess(metaService.whoami());
    }

    /**
     * 当前用户可用的命令
     *
     * @return 命令清单
     */
    @PostMapping("capabilities")
    @ApiOperation("可用命令")
    @AgentPermission
    public BaseResult<List<AgentCapabilityRespVo>> capabilities() {
        return BaseResult.ofSuccess(metaService.capabilities());
    }

    /**
     * 字典
     *
     * @param reqVo 字典名
     * @return 字典项
     */
    @PostMapping("dict")
    @ApiOperation("字典")
    @AgentPermission
    public BaseResult<List<AgentDictItemRespVo>> dict(@Validated @RequestBody AgentDictReqVo reqVo) {
        return metaService.dict(reqVo.getName());
    }

    /**
     * 写操作的字段清单（必填、默认值、取值来源）
     *
     * @param reqVo 写操作
     * @return 字段清单
     */
    @PostMapping("fields")
    @ApiOperation("写操作字段")
    @AgentPermission
    public BaseResult<List<AgentFieldRespVo>> fields(@Validated @RequestBody AgentFieldReqVo reqVo) {
        return metaService.fields(reqVo);
    }

    /**
     * 写操作某个选项字段的可选值
     *
     * @param reqVo 写操作、字段键、依赖字段、关键字
     * @return 可选值
     */
    @PostMapping("options")
    @ApiOperation("写操作字段可选值")
    @AgentPermission
    public BaseResult<List<AgentFieldOptionRespVo>> options(@Validated @RequestBody AgentFieldReqVo reqVo) {
        return metaService.options(reqVo);
    }

    /**
     * CLI 版本信息
     *
     * @return 版本
     */
    @PostMapping("version")
    @ApiOperation("CLI版本")
    @AgentPermission
    public BaseResult<AgentVersionRespVo> version() {
        return BaseResult.ofSuccess(metaService.version());
    }
}
