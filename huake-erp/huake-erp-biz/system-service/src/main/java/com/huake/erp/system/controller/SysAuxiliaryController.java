package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.AuxAttachmentTypeGroup;
import com.huake.erp.model.base.validation.AuxCommonGroup;
import com.huake.erp.model.base.validation.AuxSourceGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.BillTypeVO;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.system.service.SysAuxiliaryService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 辅助资料管理(SysAuxiliary)表控制层
 *
 * @author kimi
 * @since 2022-12-21
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "auxiliary")
@Api(tags = "辅助资料管理")
public class SysAuxiliaryController {
    /**
     * 服务对象
     */
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    /**
     * 辅助资料新增-通用
     *
     * @param auxiliaryVo 辅助资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/common")
    @ApiOperation(value = "辅助资料新增-通用", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料新增-通用", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertCommon(
            @Validated({AuxCommonGroup.class}) @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.insertAuxiliary(auxiliaryVo);

    }

    /**
     * 辅助资料新增-客户来源
     *
     * @param auxiliaryVo 辅助资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/source")
    @ApiOperation(value = "辅助资料新增-客户来源", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料新增-客户来源", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertSource(
            @Validated({AuxSourceGroup.class})
            @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.insertAuxiliary(auxiliaryVo);
    }

    /**
     * 辅助资料新增-附件类型
     *
     * @param auxiliaryVo 辅助资料新增信息
     * @return 是否成功
     */
    @PostMapping("insert/attachmentType")
    @ApiOperation(value = "辅助资料新增-附件类型/费用项目", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料新增-附件类型", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insertAttachmentType(
            @Validated({AuxAttachmentTypeGroup.class})
            @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.insertAuxiliary(auxiliaryVo);
    }

    /**
     * 辅助资料-修改-通用
     *
     * @param auxiliaryVo 辅助资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/common")
    @ApiOperation(value = "辅助资料-修改-通用", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料修改-通用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateCommon(
            @Validated({UpdateGroup.class, AuxCommonGroup.class})
            @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.updateAuxiliary(auxiliaryVo);
    }

    /**
     * 辅助资料修改-客户来源
     *
     * @param auxiliaryVo 辅助资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/source")
    @ApiOperation(value = "辅助资料修改-客户来源", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料修改-客户来源", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateSource(
            @Validated({UpdateGroup.class, AuxSourceGroup.class})
            @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.updateAuxiliary(auxiliaryVo);
    }

    /**
     * 辅助资料修改-附件类型
     *
     * @param auxiliaryVo 辅助资料修改信息
     * @return 是否成功
     */
    @PostMapping("update/attachmentType")
    @ApiOperation(value = "辅助资料修改-附件类型", notes = "auxiliaryVo")
    @SysLog(value = "辅助资料修改-附件类型", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateAttachmentType(
            @Validated({UpdateGroup.class, AuxAttachmentTypeGroup.class})
            @RequestBody SysAuxiliaryVo auxiliaryVo) {
        return sysAuxiliaryService.updateAuxiliary(auxiliaryVo);
    }

    /**
     * 查询单条辅助资料
     *
     * @param id 主键
     * @return 查询结果
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询单条辅助资料", notes = "id")
    public BaseResult<SysAuxiliaryPageVo> getAuxiliaryById(
            @PathVariable("id") Long id) {
        return sysAuxiliaryService.getAuxiliaryById(id);
    }

    /**
     * 查询辅助资料列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "查询辅助资料列表", notes = "auxiliaryList")
    public BaseResult<List<SysAuxiliaryPageVo>> getAuxiliaryList(
            @Valid @RequestBody SysAuxiliaryReqVo auxiliaryReqVo) {
        return BaseResult.ofSuccess(sysAuxiliaryService.getAuxiliaryList(auxiliaryReqVo));
    }

    /**
     * 查询辅助资料分页列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询辅助资料分页列表", notes = "auxiliaryList")
    public BaseResult<Page<SysAuxiliaryPageVo>> getAuxiliaryPage(
            @Valid @RequestBody SysAuxiliaryReqVo auxiliaryReqVo) {
        return sysAuxiliaryService.getAuxiliaryPage(auxiliaryReqVo);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除辅助资料", notes = "idList")
    @SysLog(value = "批量删除辅助资料", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return sysAuxiliaryService.delete(idList);
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 主键集合及启用禁用状态
     * @return 是否成功
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "批量启用禁用辅助资料", notes = "idList")
    @SysLog(value = "批量启用禁用辅助资料", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@RequestBody EnableOrDisableReqVo reqVo) {
        return sysAuxiliaryService.enableOrDisable(reqVo);
    }

    @PostMapping("/get/bill/type")
    @ApiOperation("获取单据类型枚举")
    public BaseResult<List<BillTypeVO>> getBizSourceBillTypeEnum() {
        return BaseResult.ofSuccess(sysAuxiliaryService.getBizSourceBillTypeEnum());
    }

}

