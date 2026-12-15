package com.huake.erp.system.controller.rule;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.vo.req.SysRuleBillPageReq;
import com.huake.erp.model.system.vo.req.SysRuleBillReq;
import com.huake.erp.model.system.vo.resp.SysModuleBillVo;
import com.huake.erp.model.system.vo.resp.SysRuleBillForCode;
import com.huake.erp.model.system.vo.resp.SysRuleBillSimpleVo;
import com.huake.erp.model.system.vo.resp.SysRuleModuleMenuResp;
import com.huake.erp.system.service.rule.SysRuleBillService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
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
import java.util.ArrayList;
import java.util.List;

/**
 * 单据配置管理 控制层
 *
 * @author wangkai
 * @since 2023-03-15
 */
@RestController
@Api(tags = "单据配置管理")
@RequestMapping(ApiUrlConstant.SYSTEM + "v1/rule/bill")
public class SysRuleBillController {

    @Resource
    private SysRuleBillService sysRuleBillService;

    /**
     * 系统单据-分页查询
     *
     * @param req 入参
     * @return 结果
     */
    @PostMapping("page")
    @ApiOperation(value = "系统单据-分页查询", notes = "系统单据-分页查询")
    public BaseResult<Page<SysRuleBill>> pageBill(@RequestBody @Valid SysRuleBillPageReq req) {
        return sysRuleBillService.pageByMenu(req);
    }

    /**
     * 系统模块-系统单据 树结构
     *
     * @return 结果
     */
    @GetMapping("tree")
    @ApiOperation(value = "系统单据-系统模块-系统单据 树结构", notes = "系统单据-系统模块-系统单据 树结构")
    public BaseResult<List<SysModuleBillVo>> moduleBillTree() {
        return sysRuleBillService.systemDocuments();
    }

    /**
     * 系统单据-查询模块下的所有菜单
     *
     * @param moduleId 模块ID
     * @return 结果
     */
    @PostMapping("menu")
    @ApiOperation(value = "系统单据-查询模块下的所有菜单（含目录）", notes = "选择菜单下拉调用")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "moduleId", value = "模块ID", required = true, dataTypeClass = Long.class)
    })
    public BaseResult<List<SysRuleModuleMenuResp>> listMenuForModule(Long moduleId) {
        return sysRuleBillService.listMenuForModule(moduleId);
    }

    /**
     * 系统单据-一级单据列表查询
     *
     * @param moduleId 模块ID
     * @return 结果
     */
    @PostMapping("list")
    @ApiOperation(value = "系统单据-查询模块下的一级单据列表", notes = "只返回指定模块的一级单据，选择上级单据时使用")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "moduleId", value = "模块ID", required = true, dataTypeClass = Long.class)
    })
    public BaseResult<List<SysRuleBill>> listFirstBill(Long moduleId) {
        return BaseResult.ofSuccess(sysRuleBillService.listFirstByMenu(moduleId));
    }

    /**
     * 系统单据-一级单据列表查询
     *
     * @param moduleId 模块ID
     * @return 结果
     */
    @PostMapping("listForCodeRuleWithUseFlag")
    @ApiOperation(value = "系统单据-编码规则-查询模块下的一级单据列表", notes = "编码规则绑定单据使用")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "moduleId", value = "模块ID", required = true, dataTypeClass = Long.class)
    })
    public BaseResult<List<SysRuleBillForCode>> listBillForCode(Long moduleId) {
        return BaseResult.ofSuccess(sysRuleBillService.listBillForCode(moduleId));
    }

    /**
     * 系统单据-一级单据列表查询
     *
     * @return 结果
     */
    @PostMapping("listAll")
    @ApiOperation(value = "系统单据-查询所有一级单据列表", notes = "返回所有一级单据")
    public BaseResult<List<SysRuleBill>> listFirst() {
        return sysRuleBillService.listAll();
    }

    /**
     * 系统单据-查询可配置流程的单据
     *
     * @return 结果
     */
    @PostMapping("listForApprove")
    @ApiOperation(value = "系统单据-查询可配置流程的单据", notes = "返回树")
    public BaseResult<List<SysModuleBillVo>> listForApprove() {
        return sysRuleBillService.moduleBillTree(true, null, null);
    }

    /**
     * 系统单据-查询可配置编码规则的单据
     *
     * @return 结果
     */
    @PostMapping("listForCodeRule")
    @ApiOperation(value = "系统单据-查询可配置编码规则的单据", notes = "返回树")
    public BaseResult<List<SysModuleBillVo>> listForCodeRule() {
        return sysRuleBillService.moduleBillTree(null, true, null);
    }

    /**
     * 系统单据-查询可配置打印模板的单据
     *
     * @return 结果
     */
    @PostMapping("listForPrint")
    @ApiOperation(value = "系统单据-查询可配置打印模板的单据", notes = "返回树")
    public BaseResult<List<SysModuleBillVo>> listForPrint() {
        return sysRuleBillService.moduleBillTree(null, null, true);
    }

    /**
     * 系统单据-获取所有可打印的单据列表（仅返回id和名称）
     * 用于系统参数-系统设置中的单据下拉列表
     *
     * @return 结果
     */
    @GetMapping("listPrintEnabledBills")
    @ApiOperation(value = "系统单据-获取可打印单据列表", notes = "仅返回id和名称，用于系统参数设置的单据下拉选项")
    public BaseResult<List<SysRuleBillSimpleVo>> listPrintEnabledBills() {
        BaseResult<List<SysModuleBillVo>> treeResult = sysRuleBillService.moduleBillTree(null, null, true);
        if (!treeResult.isSuccess() || treeResult.getData() == null) {
            return BaseResult.ofSuccess(new java.util.ArrayList<>());
        }

        List<SysRuleBillSimpleVo> result = new ArrayList<>();
        for (SysModuleBillVo module : treeResult.getData()) {
            if (module.getBillList() != null) {
                for (SysRuleBill bill : module.getBillList()) {
                    SysRuleBillSimpleVo simpleVo = new SysRuleBillSimpleVo();
                    simpleVo.setId(bill.getId());
                    simpleVo.setBillName(bill.getBillName());
                    result.add(simpleVo);
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }


    /**
     * 系统单据-详情
     *
     * @param id 单据ID
     * @return 结果
     */
    @GetMapping("{id}")
    @ApiOperation(value = "系统单据-详情", notes = "系统单据-详情")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "id", value = "单据ID", required = true, dataTypeClass = Long.class)
    })
    public BaseResult<SysRuleBill> getBill(@PathVariable Long id) {
        return sysRuleBillService.getSysRuleBill(id);
    }


    /**
     * 系统单据-新增
     *
     * @param billReq 实体对象
     * @return 结果
     */
    @PostMapping
    @ApiOperation(value = "系统单据-新增", notes = "系统单据-新增")
    public BaseResult<Integer> insertBill(@RequestBody @Valid SysRuleBillReq billReq) {
        return sysRuleBillService.insert(billReq);
    }


    /**
     * 系统单据-修改
     *
     * @param billReq 实体对象
     * @return 结果
     */
    @PutMapping
    @ApiOperation(value = "系统单据-修改", notes = "系统单据-修改")
    public BaseResult<Integer> updateBill(@RequestBody @Valid SysRuleBillReq billReq) {
        return sysRuleBillService.update(billReq);
    }


    /**
     * 系统单据-删除
     *
     * @param idList 主键结合
     * @return 结果
     */
    @DeleteMapping
    @ApiOperation(value = "系统单据-删除", notes = "系统单据-删除")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "idList", value = "单据ID列表", required = true, dataTypeClass = List.class)
    })
    public BaseResult<Integer> deleteBill(@RequestBody List<Long> idList) {
        return sysRuleBillService.delete(idList);
    }
}
