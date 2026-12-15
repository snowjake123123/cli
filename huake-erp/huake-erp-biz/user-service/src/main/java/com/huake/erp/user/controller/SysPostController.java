package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.vo.req.SysPostModifyFieldVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.vo.req.SysPostFindUserReqVo;
import com.huake.erp.user.vo.req.SysPostHrEnableOrDisableVo;
import com.huake.erp.user.vo.req.SysPostHrSaveVo;
import com.huake.erp.user.vo.req.SysPostReqVo;
import com.huake.erp.user.vo.resp.SysOrgTreeVo;
import com.huake.erp.user.vo.resp.SysPostVo;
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
import java.util.Objects;

/**
 * 岗位表(SysPost)表控制层
 *
 * @author sunxk
 * @since 2022-12-26
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "post/")
@Api(tags = "岗位管理")
public class SysPostController {

    @Resource
    private SysPostService sysPostService;

    /**
     * 分页查询
     *
     * @param reqVo 分页对象
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "岗位分页列表")
    public BaseResult<Page<SysPostVo>> queryByPage(@RequestBody SysPostReqVo reqVo) {
        return this.sysPostService.getPage(reqVo);
    }

    /**
     * 查询列表
     *
     * @return 组织列表
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "岗位列表")
    public BaseResult<List<SysPostVo>> list(@RequestBody SysPostReqVo reqVo) {
        return BaseResult.ofSuccess(this.sysPostService.getList(reqVo));
    }

    /**
     * 组织树
     *
     * @return 组织树
     */
    @PostMapping(value = "tree")
    @ApiOperation(value = "岗位组织树", notes = "postTree")
    public BaseResult<List<SysOrgTreeVo>> tree() {
        return sysPostService.postTree();
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询岗位")
    public BaseResult<SysPostVo> queryById(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(sysPostService.queryById(id));
    }


    /**
     * 新增数据
     *
     * @param sysPost 实体
     * @return 新增结果
     */
    @PostMapping("add")
    @ApiOperation(value = "新建岗位")
    @SysLog(value = "新建岗位", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody SysPost sysPost) {
        return this.sysPostService.insert(sysPost);
    }

    /**
     * 编辑数据
     *
     * @param sysPost 实体
     * @return 编辑结果
     */
    @PostMapping("edit")
    @ApiOperation(value = "编辑岗位")
    @SysLog(value = "编辑岗位", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody SysPost sysPost) {
        return this.sysPostService.update(sysPost);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除岗位")
    @SysLog(value = "批量删除岗位", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteByIds(@RequestBody List<Long> idList) {
        return this.sysPostService.deleteByIds(idList);
    }

    /**
     * 岗位启用|停用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作岗位|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "岗位启用|停用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysPostService.enableOrDisable(reqVo);
    }

    /**
     * 启用禁用校验
     */
    @PostMapping(value = "checkDisable")
    @ApiOperation(value = "启用禁用校验")
    @SysLog(value = "启用禁用校验", logType = LogEnumType.QUERY)
    public BaseResult<Integer> checkDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysPostService.checkDisable(reqVo);
    }

    @PostMapping("/funnel/dept")
    @ApiOperation(value = "岗位管理-部门漏斗")
    public BaseResult<List<DeptIdName>> deptFunnel(@RequestBody SysPostReqVo reqVo) {
        return sysPostService.deptFunnel(reqVo);
    }

    @PostMapping("/findByDept")
    @ApiOperation(value = "查询部门关联岗位")
    public BaseResult<List<SysPost>> findByDept(@RequestBody List<Long> deptIdList) {
        return BaseResult.ofSuccess(sysPostService.findByDept(deptIdList));
    }

    /**
     * 按岗位集合查询关联用户（不叠加部门过滤）。
     *
     * @param postIdList 岗位ID集合
     * @return 用户列表
     */
    @PostMapping("/findUserByPost")
    @ApiOperation(value = "查询岗位关联用户")
    public BaseResult<List<SysUser>> findUserByPost(@RequestBody List<Long> postIdList) {
        return BaseResult.ofSuccess(sysPostService.findUserByPost(postIdList));
    }

    /**
     * 按部门+岗位查询用户（并且关系：仅返回所选部门下所选岗位的人员）。
     *
     * @param reqVo 岗位ID集合 + 可选部门ID集合
     * @return 用户列表
     */
    @PostMapping("/findUserByPostAndDept")
    @ApiOperation(value = "查询岗位关联用户（可选叠加部门并且过滤）")
    public BaseResult<List<SysUser>> findUserByPostAndDept(@RequestBody SysPostFindUserReqVo reqVo) {
        return BaseResult.ofSuccess(sysPostService.findUserByPostAndDept(reqVo));
    }

    @PostMapping("hr/page")
    @ApiOperation(value = "岗位分页列表(HR专用)")
    public BaseResult<Page<SysPostVo>> hrPage(@RequestBody SysPostReqVo reqVo) {
        return this.sysPostService.getHrPage(reqVo);
    }

    @PostMapping("hr/add")
    @ApiOperation(value = "新建岗位(HR专用)")
    @SysLog(value = "新建岗位(HR专用)", logType = LogEnumType.INSERT)
    public BaseResult<Long> hrAdd(@Validated @RequestBody SysPostHrSaveVo saveVo) {
        return sysPostService.hrInsert(saveVo);
    }

    @PostMapping("hr/edit")
    @ApiOperation(value = "编辑岗位(HR专用)")
    @SysLog(value = "编辑岗位(HR专用)", logType = LogEnumType.UPDATE)
    public BaseResult<Long> hrEdit(@Validated({UpdateGroup.class}) @RequestBody SysPostHrSaveVo saveVo) {
        return sysPostService.hrUpdate(saveVo);
    }

    @PostMapping("hr/delete")
    @ApiOperation(value = "批量删除岗位(HR专用)")
    @SysLog(value = "批量删除岗位(HR专用)", logType = LogEnumType.DEL)
    public BaseResult<List<Long>> hrDelete(@RequestBody List<Long> idList) {
        return sysPostService.hrDeleteByIds(idList);
    }

    @PostMapping("hr/enableOrDisable")
    @ApiOperation(value = "批量操作岗位|启用或禁用(HR专用)")
    @SysLog(value = "岗位启用|停用(HR专用)", logType = LogEnumType.UPDATE)
    public BaseResult<List<Long>> hrEnableOrDisable(@Valid @RequestBody SysPostHrEnableOrDisableVo reqVo) {
        return sysPostService.hrEnableOrDisable(reqVo);
    }

    @PostMapping("hr/funnel/parentPost")
    @ApiOperation(value = "岗位管理(HR专用)-上级岗位漏斗")
    public BaseResult<Page<DownListVo>> funnelParentPostId(@RequestBody SysPostReqVo reqVo) {
        return sysPostService.funnelParentPostId(reqVo);
    }

    @PostMapping("hr/funnel/createBy")
    @ApiOperation(value = "岗位管理(HR专用)-创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody SysPostReqVo reqVo) {
        return sysPostService.funnelCreateBy(reqVo);
    }

    @GetMapping("hr/detail/{id}")
    @ApiOperation(value = "查询岗位详情(HR专用)")
    public BaseResult<SysPostVo> hrDetail(@PathVariable("id") Long id) {
        SysPostVo detail = sysPostService.queryById(id);
        if (Objects.isNull(detail)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(detail);
    }

    @PostMapping("hr/batch/edit/count")
    @ApiOperation(value = "获取岗位批量修改数量")
    public BaseResult<Long> batchModifyFieldCount(@Valid @RequestBody SysPostReqVo reqVo) {
        return sysPostService.batchModifyFieldCount(reqVo);
    }

    @PostMapping("hr/modify/field")
    @ApiOperation(value = "批量修改岗位字段")
    @SysLog(value = "批量修改岗位字段", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyField(@Valid @RequestBody SysPostModifyFieldVo modifyFieldVo) {
        return sysPostService.modifyField(modifyFieldVo);
    }
}

