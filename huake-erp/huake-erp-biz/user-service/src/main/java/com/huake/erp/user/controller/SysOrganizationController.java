package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.vo.req.OrgEditDataVo;
import com.huake.erp.user.vo.req.SysOrganizationReqVo;
import com.huake.erp.user.vo.req.SysOrganizationSealVo;
import com.huake.erp.user.vo.req.SysOrganizationUpsertVo;
import com.huake.erp.user.vo.resp.SysOrgTreeVo;
import com.huake.erp.user.vo.resp.SysOrganizationListVo;
import com.huake.erp.user.vo.resp.SysOrganizationPageVo;
import com.huake.erp.user.vo.resp.SysOrganizationVo;
import io.swagger.annotations.Api;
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
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 组织信息表(SysOrganization)表控制层
 *
 * @author sunxk
 * @since 2022-12-20
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "org")
@Api(tags = "组织信息管理")
public class SysOrganizationController {

    @Resource
    private SysOrganizationService sysOrganizationService;

//    @PutMapping("editOrgPwd")
//    @ApiOperation(value = "修改密码", notes = "SysAdminChangePwdVo")
//    public BaseResult<Object> editOrgPwd(@Validated @RequestBody SysAdminChangePwdVo pwdVo) {
//        return sysOrganizationService.editOrgPwd(pwdVo);
//    }

    /**
     * 组织分页列表
     *
     * @param reqVo 查询参数
     * @return page
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "组织分页列表")
    public BaseResult<Page<SysOrganizationPageVo>> page(@RequestBody SysOrganizationReqVo reqVo) {
        return this.sysOrganizationService.getPage(reqVo);
    }

    /**
     * 组织树列表
     *
     * @return 组织树列表
     */
    @GetMapping(value = "tree")
    @ApiOperation(value = "组织树列表")
    public BaseResult<List<SysOrgTreeVo>> tree() {
        return BaseResult.ofSuccess(this.sysOrganizationService.getTreeList());
    }


    /**
     * 查询组织列表
     *
     * @return 组织列表
     */
    @GetMapping(value = "list")
    @ApiOperation(value = "组织列表")
    public BaseResult<List<SysOrganizationListVo>> list() {
        return BaseResult.ofSuccess(this.sysOrganizationService.getList());
    }

    /**
     * 组织下拉菜单（新增用户档案专用）
     *
     * @return 租户下所以组织列表
     */
    @GetMapping(value = "all/list")
    @ApiOperation(value = "租户下所有组织列表")
    public BaseResult<List<SysOrganizationListVo>> allList() {
        return BaseResult.ofSuccess(this.sysOrganizationService.getAllList());
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "组织详情")
    public BaseResult<SysOrganizationVo> queryById(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(this.sysOrganizationService.queryById(id));
    }

    /**
     * 新增数据
     *
     * @param sysOrganization 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新建组织，100合同专用章101公章102logo")
    @SysLog(value = "新建组织", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated(InsertGroup.class) @RequestBody SysOrganizationUpsertVo sysOrganization) {
        return this.sysOrganizationService.insert(sysOrganization);
    }

    /**
     * 公章管理
     */
    @PostMapping(value = "seal")
    @ApiOperation(value = "公章管理，100 合同专用章， 101 公章, 173财务专用章")
    @SysLog(value = "公章管理", logType = LogEnumType.UPDATE)
    public BaseResult<Object> seal(@Validated(InsertGroup.class) @RequestBody SysOrganizationSealVo sealVo) {
        OrgEditDataVo editDataVo = new OrgEditDataVo();
        editDataVo.setOrgId(sealVo.getOrgId());
        editDataVo.setOrgCode(sealVo.getOrgCode());
        editDataVo.setOfficialSeal(sealVo.getOfficialSeal());
        editDataVo.setContractualOfficialSeal(sealVo.getContractualOfficialSeal());
        editDataVo.setFinancialSeal(sealVo.getFinancialSeal());
        editDataVo.setCustomSeal1(sealVo.getCustomSeal1());
        editDataVo.setCustomSeal2(sealVo.getCustomSeal2());
        editDataVo.setCustomSeal3(sealVo.getCustomSeal3());
        return this.sysOrganizationService.seal(sealVo, editDataVo);
    }

    @GetMapping(value = "sealSee/{id}")
    @ApiOperation(value = "公章查看")
    @SysLog(value = "公章查看", logType = LogEnumType.QUERY)
    public BaseResult<Object> sealSee(@PathVariable("id") Long id) {
        return this.sysOrganizationService.sealSee(id);
    }

    /**
     * 校验租户是否可以新增公司
     * 、
     *
     * @param tenantId 租户id
     * @return 是否可以新增
     */
    @GetMapping("/checkOrgCount/{id}")
    @ApiOperation(value = "校验租户是否可以新增公司")
    public BaseResult<Boolean> checkOrgCount(@PathVariable("id") Long tenantId) {
        return sysOrganizationService.checkOrgCount(tenantId);
    }

    /**
     * 编辑数据
     *
     * @param sysOrganizationUpsertVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑组织")
    @SysLog(value = "编辑组织", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody
                                   SysOrganizationUpsertVo sysOrganizationUpsertVo) {
        OrgEditDataVo editDataVo = sysOrganizationUpsertVo.getEditDataVo();
//        List<BizFileReqVo> fileReq = sysOrganizationUpsertVo.getFileReq();
//        Map<Integer, BizFileReqVo> fileReqVoMap = fileReq.stream()
//                .collect(Collectors.toMap(f -> Math.toIntExact(f.getObjType()), Function.identity(), (f1, f2) -> f1));
//        if (fileReqVoMap.containsKey(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType())) {
//            BizFileReqVo fileReqVo = fileReqVoMap.get(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType());
//            List<SysFileRelatedVo> addFileList = fileReqVo.getAddFileList();
//            if (CollUtil.isNotEmpty(addFileList)){
//                editDataVo.setContractualOfficialSeal(addFileList.get(0).getFileId().toString());
//            }
//        }
//        if (fileReqVoMap.containsKey(FileObjTypeEnum.OFFICIAL_SEAL.getObjType())) {
//            BizFileReqVo fileReqVo = fileReqVoMap.get(FileObjTypeEnum.OFFICIAL_SEAL.getObjType());
//            List<SysFileRelatedVo> addFileList = fileReqVo.getAddFileList();
//            if (CollUtil.isNotEmpty(addFileList)) {
//                editDataVo.setOfficialSeal(addFileList.get(0).getFileId().toString());
//            }
//        }
        return this.sysOrganizationService.update(sysOrganizationUpsertVo, editDataVo);
    }

    /**
     * 删除数据
     *
     * @param id 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除组织")
    @SysLog(value = "删除组织", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteById(@RequestParam("id") Long id) {
        return this.sysOrganizationService.deleteById(id);
    }

    /**
     * 组织机构启用|停用
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作组织机构|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "组织机构启用|停用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysOrganizationService.enableOrDisable(reqVo);
    }

    /**
     * 获取所有组织id集合 (用于历史数据的修复/初始化等操作)
     *
     * @return key: orgId value tenantId
     */
    @IgnoreAuth
    @GetMapping("allOrgMap")
    @ApiOperation(value = "获取所有组织id集合")
    public BaseResult<Map<Long, Long>> getAllOrganizationMap() {
        return BaseResult.ofSuccess(this.sysOrganizationService.getAllOrganizationMap());
    }

}

