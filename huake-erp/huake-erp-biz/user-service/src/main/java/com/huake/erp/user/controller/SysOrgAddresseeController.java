package com.huake.erp.user.controller;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.entity.SysOrgAddressee;
import com.huake.erp.user.service.SysOrgAddresseeService;
import com.huake.erp.user.vo.req.OrgAddresseeEditDataVo;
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
import java.util.List;

/**
 * 组织收信人信息表(SysOrgAddressee)表控制层
 *
 * @author kimi
 * @since 2022-11-16
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "orgAddressee")
@Api(tags = "收件人信息管理")
public class SysOrgAddresseeController {
    /**
     * 服务对象
     */
    @Resource
    private SysOrgAddresseeService sysOrgAddresseeService;


    /**
     * 查询组织收件信息列表
     *
     * @param orgIds 组织ids
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "查询组织收件信息列表", notes = "orgIds")
    public BaseResult<List<SysOrgAddressee>> getList(@RequestBody List<Long> orgIds) {
        return sysOrgAddresseeService.getList(orgIds);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询单个收件人", notes = "id")
    public BaseResult<SysOrgAddressee> queryById(@PathVariable("id") Long id) {
        return sysOrgAddresseeService.queryById(id);
    }

    /**
     * 新增数据
     *
     * @param orgAddressee 实体
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增收件人", notes = "orgAddressee")
    @SysLog(value = "新增收件人", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Validated({InsertGroup.class}) @RequestBody SysOrgAddressee orgAddressee) {
        return sysOrgAddresseeService.insert(orgAddressee);
    }

    /**
     * 编辑数据
     *
     * @param orgAddressee 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "更新收件人", notes = "orgAddressee")
    @SysLog(value = "更新收件人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody SysOrgAddressee orgAddressee) {
        OrgAddresseeEditDataVo editDataVo = new OrgAddresseeEditDataVo();
        BeanUtil.copyProperties(orgAddressee, editDataVo);
        editDataVo.setIsDefault(DefaultStatusEnum.getValueByKey(orgAddressee.getIsDefault()));
        return sysOrgAddresseeService.update(orgAddressee, editDataVo);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除收件人", notes = "idList")
    @SysLog(value = "批量删除收件人", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return sysOrgAddresseeService.delete(idList);
    }

}

