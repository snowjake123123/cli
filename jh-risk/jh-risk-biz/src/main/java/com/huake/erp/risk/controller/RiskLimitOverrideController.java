package com.huake.erp.risk.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.vo.req.RiskLimitOverrideReqVo;
import com.huake.erp.risk.model.vo.req.RiskLimitOverrideSaveVo;
import com.huake.erp.risk.model.vo.resp.RiskLimitOverrideRespVo;
import com.huake.erp.risk.service.RiskLimitOverrideService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 风控-覆盖限额控制层
 * <p>按 部门 / 角色 / 用户 维度为特定对象单独提额</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/override")
@Api(tags = "数据泄露风控-覆盖限额")
public class RiskLimitOverrideController {

    @Resource
    private RiskLimitOverrideService riskLimitOverrideService;

    /**
     * 分页查询覆盖限额
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询覆盖限额", notes = "pageNum|pageSize|scopeType|moduleId|keyword")
    public BaseResult<Page<RiskLimitOverrideRespVo>> page(@RequestBody RiskLimitOverrideReqVo reqVo) {
        return riskLimitOverrideService.pageOverride(reqVo);
    }

    /**
     * 保存单条覆盖限额（限额为空或小于等于 0 表示清除覆盖）
     *
     * @param saveVo 覆盖限额
     * @return 影响行数
     */
    @PostMapping("save")
    @ApiOperation(value = "保存覆盖限额", notes = "scopeType|scopeId|moduleId|overrideLimit")
    public BaseResult<Integer> save(@Valid @RequestBody RiskLimitOverrideSaveVo saveVo) {
        return riskLimitOverrideService.saveOverride(saveVo);
    }

    /**
     * 批量保存覆盖限额（矩阵批量编辑）
     *
     * @param saveVoList 覆盖限额集合
     * @return 影响行数
     */
    @PostMapping("batchSave")
    @ApiOperation(value = "批量保存覆盖限额", notes = "覆盖限额集合")
    public BaseResult<Integer> batchSave(@Valid @RequestBody List<RiskLimitOverrideSaveVo> saveVoList) {
        return riskLimitOverrideService.batchSaveOverride(saveVoList);
    }

    /**
     * 批量删除覆盖限额
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除覆盖限额", notes = "idList")
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return riskLimitOverrideService.delete(idList);
    }

}
