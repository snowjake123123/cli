package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.req.CommonTreeSortVo;
import com.huake.erp.user.vo.req.SysDeptReqVo;
import com.huake.erp.user.vo.req.SysDeptUpsertVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysDeptFindUserVo;
import com.huake.erp.user.vo.resp.SysDeptVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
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

/**
 * 部门的表(SysDept)表控制层
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "dept")
@Api(tags = "部门管理")
public class SysDeptController {
    /**
     * 服务对象
     */
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 分页查询所有数据
     *
     * @param deptReqVo 查询实体
     * @return 所有数据
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "部门分页列表", notes = "pageNum|pageSize")
    public BaseResult<Page<SysDeptVo>> page(@RequestBody SysDeptReqVo deptReqVo) {
        return sysDeptService.pageDept(deptReqVo);
    }

    /**
     * 部门列表
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "部门列表", notes = "deptList")
    public BaseResult<List<SysDeptVo>> list(@RequestBody SysDeptReqVo deptReqVo) {
        return sysDeptService.getDeptList(deptReqVo);
    }

    /**
     * 获取当前用户所属的部门信息
     *
     * @return 部门信息
     */
    @PostMapping(value = "userDept/list")
    @ApiOperation(value = "获取用户所属的部门信息")
    public BaseResult<List<SysUserDeptRespVo>> deptByUserIds(@RequestBody List<Long> userIds) {
        return BaseResult.ofSuccess(sysDeptService.deptByUserIds(userIds));
    }

    /**
     * 获取当前用户所属的部门信息
     *
     * @return 部门信息
     */
    @PostMapping(value = "owner/list")
    @ApiOperation(value = "获取当前用户所属的部门信息", notes = "getOwnerDept")
    public BaseResult<List<SysDept>> getOwnerDept() {
        return sysDeptService.getOwnerDept();
    }

    /**
     * 获取部门树
     *
     * @param orgId 组织ID，可选；传 orgId 仅返回该组织的部门树，不传返回全部组织
     */
    @GetMapping(value = "deptTree")
    @ApiOperation(value = "部门树", notes = "deptTree")
    public BaseResult<List<OrgTreeNode>> deptTree(@RequestParam(value = "orgId", required = false) Long orgId) {
        return sysDeptService.deptTree(orgId);
    }

    /**
     * 部门树总人数
     */
    @GetMapping(value = "deptTreeCount")
    @ApiOperation(value = "部门树总人数", notes = "deptTree")
    public BaseResult<Object> deptTreeCount() {
        return sysDeptService.deptTreeCount();
    }

    /**
     * 通过主键查询单条数据
     *
     * @param deptId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{deptId}")
    @ApiOperation(value = "查询单个部门", notes = "deptId")
    public BaseResult<SysDeptVo> get(@PathVariable Long deptId) {
        return sysDeptService.getDeptById(deptId);
    }

    /**
     * 新增数据
     *
     * @param deptVo 实体对象
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增部门", notes = "sysDept")
    @SysLog(value = "新增部门", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Validated({InsertGroup.class}) @RequestBody SysDeptUpsertVo deptVo) {
        return sysDeptService.saveDept(deptVo);
    }

    /**
     * 修改数据
     *
     * @param deptVo 实体对象
     * @return 修改结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改部门", notes = "sysDept")
    @SysLog(value = "新增部门", logType = LogEnumType.INSERT)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @Valid @RequestBody SysDeptUpsertVo deptVo) {
        return sysDeptService.updateDept(deptVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键结合
     * @return 删除结果
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除部门", notes = "idList")
    @SysLog(value = "批量删除部门", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return sysDeptService.deleteDept(idList);
    }

    /**
     * 启用禁用校验
     */
    @PostMapping(value = "checkDisable")
    @ApiOperation(value = "启用禁用校验")
    @SysLog(value = "启用禁用校验", logType = LogEnumType.QUERY)
    public BaseResult<Integer> checkDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysDeptService.checkDisable(reqVo);
    }

    /**
     * 部门启用|停用
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作部门|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "批量操作部门|启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysDeptService.enableOrDisable(reqVo);
    }

    /**
     * 部门排序
     *
     * @param sysDeptTreeSort 部门排序所需数据
     * @return 是否排序成功
     */
    @PostMapping(value = "sort")
    @ApiOperation(value = "部门排序")
    public BaseResult<Object> sort(@RequestBody @Valid CommonTreeSortVo sysDeptTreeSort) {
        return sysDeptService.sort(sysDeptTreeSort);
    }

    /**
     * 获取部门下的岗位信息和人员信息
     *
     * @return 部门 + 岗位 + 人员信息
     */
    @PostMapping(value = "getDeptFindUser")
    @ApiOperation(value = "获取部门下的岗位信息和人员信息")
    public BaseResult<SysDeptFindUserVo> getDeptFindUser() {
        return sysDeptService.getDeptFindUser();
    }

    /**
     * 获取部门下的岗位信息和人员信息（人员按当前用户数据权限过滤）
     *
     * @return 部门 + 岗位 + 数据权限范围内的人员信息
     */
    @PostMapping(value = "getDeptFindUserByDataScope")
    @ApiOperation(value = "获取部门下的岗位信息和人员信息（人员按数据权限过滤）")
    public BaseResult<SysDeptFindUserVo> getDeptFindUserByDataScope() {
        return sysDeptService.getDeptFindUserByDataScope();
    }

    /**
     * 获取部门负责人
     *
     * @param deptIds 部门id
     * @return 部门负责人
     */
    @ApiOperation("根据部门id获取部门负责人")
    @PostMapping("/deptHead")
    public BaseResult<List<PerfSchemeExamCandidate>> getDeptHead(@RequestBody List<Long> deptIds) {
        return sysDeptService.getDeptHead(deptIds);
    }

    @ApiOperation("负责人漏斗")
    @PostMapping("/funnel/person")
    public BaseResult<List<UserIdName>> personFunnel(@RequestBody SysDeptReqVo deptReqVo) {
        return sysDeptService.personFunnel(deptReqVo);
    }

    @ApiOperation("上级部门漏斗")
    @PostMapping("/funnel/superior/dept")
    public BaseResult<List<DeptIdName>> superiorDeptFunnel(@RequestBody SysDeptReqVo deptReqVo) {
        return sysDeptService.superiorDeptFunnel(deptReqVo);
    }

}
