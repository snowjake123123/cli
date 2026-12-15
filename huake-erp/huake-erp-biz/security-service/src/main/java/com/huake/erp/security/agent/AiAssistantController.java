package com.huake.erp.security.agent;

import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentIdReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.security.model.agent.AgentAssistantStatusRespVo;
import com.huake.erp.security.model.agent.AgentAuditPageReqVo;
import com.huake.erp.security.model.agent.AgentAuditRespVo;
import com.huake.erp.security.model.agent.AgentTeamTokenPageReqVo;
import com.huake.erp.security.model.agent.AgentTeamUserRespVo;
import com.huake.erp.security.model.agent.AgentTokenCreateReqVo;
import com.huake.erp.security.model.agent.AgentTokenCreateRespVo;
import com.huake.erp.security.model.agent.AgentTokenRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import javax.annotation.Resource;

/**
 * 令牌管理（ERP 右上角用户菜单）：AI Agent 令牌生成、列表、查看、吊销与操作审计查询
 *
 * <p>登录态 Bearer 访问；与 /agent/**（只接受 API 令牌）严格分开。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("/ai-assistant")
@Api(tags = "令牌管理（AI Agent）")
public class AiAssistantController {

    @Resource
    private AgentTokenService tokenService;

    @Resource
    private AgentAuditService auditService;

    @Resource
    private AgentTeamService teamService;

    /**
     * 当前用户开通状态与组织 ID
     *
     * @return 状态
     */
    @PostMapping("status")
    @ApiOperation("开通状态")
    public BaseResult<AgentAssistantStatusRespVo> status() {
        return BaseResult.ofSuccess(tokenService.status());
    }

    /**
     * 当前账号的令牌列表
     *
     * @return 令牌列表
     */
    @PostMapping("token/list")
    @ApiOperation("令牌列表")
    public BaseResult<List<AgentTokenRespVo>> tokenList() {
        return BaseResult.ofSuccess(tokenService.list());
    }

    /**
     * 生成令牌（响应含明文，禁止缓存）
     *
     * @param reqVo 名称与有效期
     * @return 令牌明文
     */
    @PostMapping("token/create")
    @ApiOperation("生成令牌")
    public ResponseEntity<BaseResult<AgentTokenCreateRespVo>> tokenCreate(@Validated @RequestBody AgentTokenCreateReqVo reqVo) {
        BaseResult<AgentTokenCreateRespVo> result;
        try {
            result = BaseResult.ofSuccess(tokenService.create(reqVo));
        } catch (AgentAccessException e) {
            result = AgentResults.fail(e);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    /**
     * 查看令牌明文（仅本人有效令牌，响应禁止缓存）
     *
     * @param reqVo 令牌 ID
     * @return 令牌明文
     */
    @PostMapping("token/reveal")
    @ApiOperation("查看令牌")
    public ResponseEntity<BaseResult<AgentTokenCreateRespVo>> tokenReveal(@Validated @RequestBody AgentIdReqVo reqVo) {
        BaseResult<AgentTokenCreateRespVo> result;
        try {
            result = BaseResult.ofSuccess(tokenService.reveal(reqVo.getId()));
        } catch (AgentAccessException e) {
            result = AgentResults.fail(e);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    /**
     * 吊销令牌，立即生效
     *
     * @param reqVo 令牌 ID
     * @return 是否成功
     */
    @PostMapping("token/revoke")
    @ApiOperation("销毁令牌")
    public BaseResult<Boolean> tokenRevoke(@Validated @RequestBody AgentIdReqVo reqVo) {
        try {
            tokenService.revoke(reqVo.getId());
            return BaseResult.ofSuccess(Boolean.TRUE);
        } catch (AgentAccessException e) {
            return AgentResults.fail(e);
        }
    }

    /**
     * 操作审计分页（本人在当前组织的操作）
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("audit/page")
    @ApiOperation("操作审计分页")
    public BaseResult<AgentPageRespVo<AgentAuditRespVo>> auditPage(@RequestBody AgentAuditPageReqVo reqVo) {
        return BaseResult.ofSuccess(auditService.page(reqVo));
    }


    /**
     * 令牌管理的人员筛选项：数据权限内有过令牌的人员
     *
     * @return 人员
     */
    @PostMapping("team/users")
    @ApiOperation("团队人员")
    public BaseResult<List<AgentTeamUserRespVo>> teamUsers() {
        return BaseResult.ofSuccess(teamService.users());
    }

    /**
     * 令牌管理分页（系统设置 → 安全设置 → 令牌管理）：数据权限内人员的令牌，不含明文
     *
     * @param reqVo 筛选条件
     * @return 分页
     */
    @PostMapping("team/token/page")
    @ApiOperation("团队令牌分页")
    public BaseResult<AgentPageRespVo<AgentTokenRespVo>> teamTokenPage(@RequestBody AgentTeamTokenPageReqVo reqVo) {
        return BaseResult.ofSuccess(tokenService.teamPage(teamService.scopeTokenOwners(reqVo.getUserIdList()), reqVo.getKeyword(),
                AgentPageUtil.pageNum(reqVo.getPageNum()), AgentPageUtil.pageSize(reqVo.getPageSize())));
    }

    /**
     * 令牌管理中销毁令牌（离职、转岗、发现异常时立即断开），立即生效
     *
     * @param reqVo 令牌 ID
     * @return 是否成功
     */
    @PostMapping("team/token/revoke")
    @ApiOperation("销毁下级令牌")
    public BaseResult<Boolean> teamTokenRevoke(@Validated @RequestBody AgentIdReqVo reqVo) {
        try {
            tokenService.revoke(reqVo.getId(), teamService.scopeTokenOwners(null).keySet());
            return BaseResult.ofSuccess(Boolean.TRUE);
        } catch (AgentAccessException e) {
            return AgentResults.fail(e);
        }
    }
}
