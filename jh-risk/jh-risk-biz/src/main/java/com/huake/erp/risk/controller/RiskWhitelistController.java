package com.huake.erp.risk.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.model.entity.RiskWhitelist;
import com.huake.erp.risk.model.entity.RiskWhitelistRole;
import com.huake.erp.risk.model.vo.req.RiskWhitelistReqVo;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRespVo;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRoleRespVo;
import com.huake.erp.risk.service.RiskWhitelistService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 风控-例外白名单控制层
 * <p>module_id = 0 表示该用户在全部受控模块下豁免</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/whitelist")
@Api(tags = "数据泄露风控-例外白名单")
public class RiskWhitelistController {

    @Resource
    private RiskWhitelistService riskWhitelistService;

    /**
     * 分页查询白名单
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询白名单", notes = "pageNum|pageSize|keyword|moduleId|status")
    public BaseResult<Page<RiskWhitelistRespVo>> page(@RequestBody RiskWhitelistReqVo reqVo) {
        return riskWhitelistService.pageWhitelist(reqVo);
    }

    /**
     * 新增白名单
     *
     * @param whitelist 白名单
     * @return 影响行数
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增白名单", notes = "userId|moduleId|remarks")
    public BaseResult<Integer> insert(@Valid @RequestBody RiskWhitelist whitelist) {
        return riskWhitelistService.insert(whitelist);
    }

    /**
     * 修改白名单
     *
     * @param whitelist 白名单
     * @return 影响行数
     */
    @PostMapping("update")
    @ApiOperation(value = "修改白名单", notes = "whiteId|moduleId|remarks")
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody RiskWhitelist whitelist) {
        return riskWhitelistService.update(whitelist);
    }

    /**
     * 批量保存白名单（一个用户可豁免多个模块）
     *
     * @param whitelist userId|moduleIds(0=全部模块)|status|remarks，按用户整体替换
     * @return 影响行数
     */
    @PostMapping("batchSave")
    @ApiOperation(value = "批量保存白名单", notes = "userId|moduleIds(0=全部模块)|status|remarks，按用户整体替换")
    public BaseResult<Integer> batchSave(@RequestBody RiskWhitelist whitelist) {
        return riskWhitelistService.batchSave(whitelist.getUserId(), whitelist.getModuleIds(),
                whitelist.getStatus(), whitelist.getRemarks());
    }

    /**
     * 生成总经理默认白名单（存量租户数据回填）
     *
     * @param orgIds 组织ID集合，可选；为空则处理全部组织。幂等，返回本次新增条数
     * @return 新增条数
     */
    @PostMapping("gmDefault")
    @ApiOperation(value = "生成总经理默认白名单", notes = "body 传 orgIds 可选（空=全部组织），幂等，返回新增条数")
    public BaseResult<Integer> generateGmDefault(@RequestBody(required = false) List<Long> orgIds) {
        return BaseResult.ofSuccess(riskWhitelistService.generateGmDefaultWhitelist(orgIds));
    }

    /**
     * 查询角色白名单（按角色聚合：一个角色一行）
     *
     * @return 角色白名单列表
     */
    @PostMapping("roleList")
    @ApiOperation(value = "查询角色白名单", notes = "按角色聚合展示，如总经理角色全部模块豁免")
    public BaseResult<List<RiskWhitelistRoleRespVo>> roleList() {
        return riskWhitelistService.listRoleWhitelist();
    }

    /**
     * 批量保存角色白名单（一个角色可豁免多个模块）
     *
     * @param roleWhitelist roleId|moduleIds(0=全部模块)|status|remarks，按角色整体替换
     * @return 影响行数
     */
    @PostMapping("roleBatchSave")
    @ApiOperation(value = "批量保存角色白名单", notes = "roleId|moduleIds(0=全部模块)|status|remarks，按角色整体替换")
    public BaseResult<Integer> roleBatchSave(@RequestBody RiskWhitelistRole roleWhitelist) {
        return riskWhitelistService.batchSaveRole(roleWhitelist.getRoleId(), roleWhitelist.getModuleIds(),
                roleWhitelist.getStatus(), roleWhitelist.getRemarks());
    }

    /**
     * 批量删除角色白名单
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    @PostMapping("roleDelete")
    @ApiOperation(value = "批量删除角色白名单", notes = "idList")
    public BaseResult<Integer> roleDelete(@RequestBody List<Long> idList) {
        return riskWhitelistService.deleteRole(idList);
    }

    /**
     * 启用/停用角色白名单
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @PostMapping("roleEnableOrDisable")
    @ApiOperation(value = "启用/停用角色白名单", notes = "idList|status")
    public BaseResult<Integer> roleEnableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return riskWhitelistService.enableOrDisableRole(reqVo);
    }

    /**
     * 批量删除白名单
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除白名单", notes = "idList")
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return riskWhitelistService.delete(idList);
    }

    /**
     * 启用/停用白名单
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "启用/停用白名单", notes = "idList|status")
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return riskWhitelistService.enableOrDisable(reqVo);
    }

}
