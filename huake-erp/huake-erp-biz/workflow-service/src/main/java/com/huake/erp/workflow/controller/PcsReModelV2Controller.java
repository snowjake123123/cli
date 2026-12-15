package com.huake.erp.workflow.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.req.PcsReModelPageV2Vo;
import com.huake.erp.model.workflow.vo.req.PcsReModelSaveV2;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.workflow.service.PcsReModelService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;


/**
 * 定义-流程模型(PcsReModel)表控制层
 *
 * @author wangkai
 * @since 2023-02-23
 */
@RestController
@Api(tags = "流程模型管理V2.0")
@RequestMapping(ApiUrlConstant.WORKFLOW + "v2/re/model")
public class PcsReModelV2Controller {
    /**
     * 服务对象
     */
    @Resource
    private PcsReModelService pcsReModelService;

    /**
     * 分页查询所有数据
     *
     * @param pageVo 分页对象
     * @return 所有数据
     */
    @PostMapping("/page")
    @ApiOperation(value = "列表-分页查询", notes = "pageVo")
    public BaseResult<Page<PcsReModelVo>> pageAll(@RequestBody PcsReModelPageV2Vo pageVo) {
        return pcsReModelService.pageListV2(pageVo);
    }

    /**
     * 流程模型详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "详情", notes = "id")
    public BaseResult<PcsReModelVo> detail(@PathVariable Long id) {
        return BaseResult.ofSuccess(this.pcsReModelService.getModel(id));
    }

    /**
     * 保存流程模型
     *
     * @param modelSave 保存入参
     * @return 保存结果
     */
    @PostMapping("/save")
    @ApiOperation(value = "保存", notes = "modelSave")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<PcsReModelVo> save(@RequestBody @Valid PcsReModelSaveV2 modelSave) {
        return pcsReModelService.save(modelSave);
    }

    /**
     * 保存流程模型并部署
     *
     * @param modelSave 保存入参
     * @return 保存结果
     */
    @PostMapping("/save_deploy")
    @ApiOperation(value = "保存并部署", notes = "modelSave")
    @SysLog(value = "保存并部署", logType = LogEnumType.UPDATE)
    public BaseResult<PcsReModelVo> saveAndDeploy(@RequestBody @Valid PcsReModelSaveV2 modelSave) {
        return pcsReModelService.saveAndDeploy(modelSave);
    }

    /**
     * 部署
     *
     * @param id 主键
     * @return 保存结果
     */
    @PostMapping("/deploy/{id}")
    @ApiOperation(value = "部署", notes = "id")
    @SysLog(value = "部署", logType = LogEnumType.UPDATE)
    public BaseResult<Object> deploy(@PathVariable("id") Long id) {
        return pcsReModelService.deployAndEnable(id);
    }

    /**
     * 取消部署
     *
     * @param id 主键
     * @return 保存结果
     */
    @PostMapping("/cancel/{id}")
    @ApiOperation(value = "取消部署", notes = "id")
    @SysLog(value = "取消部署", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return pcsReModelService.cancel(id);
    }

    /**
     * 查询流程模型ID
     *
     * @param menuId 菜单ID
     * @return 新增结果
     */
    @GetMapping("byBill/{menuId}")
    @ApiOperation(value = "查询流程模型ID", notes = "查询流程模型ID")
    public BaseResult<List<PcsReModel>> getModelIdByBill(@PathVariable Long menuId, @RequestParam(value = "operation", required = false) Integer operation) {
        return BaseResult.ofSuccess(pcsReModelService.getModelIdByBill(menuId, operation));
    }

    /**
     * 删除
     *
     * @param idList 模型Id集合
     * @return 成功操作数
     */
    @DeleteMapping
    @ApiOperation(value = "删除", notes = "idList")
    @SysLog(value = "删除", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return pcsReModelService.deleteList(idList);
    }


    /**
     * 获取组织信息
     *
     * @param billId 单据ID
     * @return 组织信息
     */
    @GetMapping("/org/{billId}")
    @ApiOperation(value = "获取组织信息")
    public BaseResult<List<SysOrganization>> getOrganizationListByBillId(@PathVariable("billId") Long billId) {
        return pcsReModelService.getOrganizationListByBillId(billId);
    }

    @PostMapping("/copy/{id}")
    @ApiOperation(value = "复制")
    @SysLog(value = "复制", logType = LogEnumType.UPDATE)
    public BaseResult<Object> copy(@PathVariable("id") Long id) {
        return pcsReModelService.copy(id);
    }

}

