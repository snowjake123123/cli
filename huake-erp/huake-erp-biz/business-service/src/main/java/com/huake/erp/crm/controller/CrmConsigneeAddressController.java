package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmConsigneeAddressService;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressReqVo;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeAddressPageVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeOrderAddressVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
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
 * 客户收件地址表(CrmConsigneeAddress)表控制层
 *
 * @author kimi
 * @since 2022-11-28
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "consigneeAddress")
@Api(tags = "客户收件地址管理")
public class CrmConsigneeAddressController {
    /**
     * 服务对象
     */
    @Resource
    private CrmConsigneeAddressService crmConsigneeAddressService;

    /**
     * 分页查询
     *
     * @param consigneeAddressReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询所有收件地址", notes = "consigneeAddressReqVo")
    public BaseResult<Page<CrmConsigneeAddressPageVo>> getConsigneeAddressListByPage(
            @RequestBody CrmConsigneeAddressReqVo consigneeAddressReqVo) {
        return crmConsigneeAddressService.getConsigneeAddressListByPage(consigneeAddressReqVo);
    }

    /**
     * 分页查询单个客户的收件地址列表
     *
     * @param customerId 客户id
     * @param pageSize   分页对象
     * @param pageNum    分页对象
     * @return 查询结果
     */
    @PostMapping("pageBycustomerId")
    @ApiOperation(value = "分页查询单个客户的收件地址列表", notes = "customerId|pageNum|pageSize")
    public BaseResult<Page<CrmConsigneeAddressPageVo>> getConsigneeAddressListByPage(
            @RequestParam("customerId") Long customerId,
            @RequestParam("pageNum") Integer pageNum,
            @RequestParam("pageSize") Integer pageSize) {
        return crmConsigneeAddressService.getCrmConsigneeAddressListPageByCustomerId(customerId, pageNum, pageSize);
    }

    /**
     * 查询所有收件地址列表
     *
     * @param consigneeAddressReqVo 客户收件地址筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询所有收件地址列表", notes = "consigneeAddressList")
    public BaseResult<List<CrmConsigneeAddressPageVo>> getConsigneeAddressList(
            @RequestBody CrmConsigneeAddressReqVo consigneeAddressReqVo) {
        return crmConsigneeAddressService.getConsigneeAddressList(consigneeAddressReqVo);
    }

    /**
     * 查询单个客户的收件地址列表
     *
     * @param customerId 客户id
     * @return 查询结果
     */
    @PostMapping("listByCustomerId")
    @ApiOperation(value = "查询单个客户的收件地址列表", notes = "consigneeAddressList")
    public BaseResult<List<CrmConsigneeAddressPageVo>> getConsigneeAddressList(
            @RequestParam("customerId") Long customerId) {
        return crmConsigneeAddressService.getCrmConsigneeAddressListByCustomerId(customerId);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param addressId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{addressId}")
    @ApiOperation(value = "通过主键查询单条数据", notes = "addressId")
    public BaseResult<CrmConsigneeAddressPageVo> selectOne(
            @PathVariable("addressId") Long addressId) {
        return crmConsigneeAddressService.queryById(addressId);
    }

    /**
     * 新增数据
     *
     * @param consigneeAddressVo 实体
     * @return 新增结果
     */
    @PostMapping("add")
    @SysLog(value = "新增", logType = LogEnumType.INSERT)
    @ApiOperation(value = "新增", notes = "consigneeAddressVo")
    public BaseResult<Integer> add(
            @Validated({InsertGroup.class})
            @RequestBody CrmConsigneeAddressVo consigneeAddressVo) {
        return crmConsigneeAddressService.insert(consigneeAddressVo);
    }

    /**
     * 编辑数据
     *
     * @param consigneeAddressVo 实体
     * @return 编辑结果
     */
    @PostMapping("edit")
    @SysLog(value = "更新", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "更新", notes = "consigneeAddressVo")
    public BaseResult<Integer> edit(
            @Validated({UpdateGroup.class})
            @RequestBody CrmConsigneeAddressVo consigneeAddressVo) {
        return crmConsigneeAddressService.update(consigneeAddressVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @SysLog(value = "批量删除", logType = LogEnumType.DEL)
    @ApiOperation(value = "批量删除", notes = "idList")
    public BaseResult<Integer> deleteById(@RequestBody List<Long> idList) {
        return crmConsigneeAddressService.delete(idList);
    }

    /**
     * 根据客户id批量删除数据
     *
     * @param customerIdList 客户id集合
     * @return 是否成功
     */
    @PostMapping("deleteByCustomerId")
    @SysLog(value = "根据客户id批量删除数据", logType = LogEnumType.DEL)
    @ApiOperation(value = "根据客户id批量删除数据", notes = "customerIdList")
    public BaseResult<List<Integer>> deleteByCustomerId(
            @RequestBody List<Long> customerIdList) {
        return crmConsigneeAddressService.deleteByCustomerId(customerIdList);
    }

    /**
     * 启用禁用
     *
     * @param reqVo 启用禁用视图
     * @return 删除是否成功
     */
    @PostMapping("enableOrDisable")
    @SysLog(value = "启用禁用", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "启用禁用 0启用 1禁用", notes = "reqVo")
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody
                                               EnableOrDisableReqVo reqVo) {
        return crmConsigneeAddressService.enableOrDisable(reqVo);
    }

    /**
     * 订单获取客户地址信息 先取默认地址 后取最新的地址
     *
     * @param customerId 客户id
     * @return 返回客户信息
     */
    @GetMapping("/address/{customerId}")
    @ApiOperation(value = "订单获取客户地址信息", notes = "reqVo")
    public BaseResult<List<CrmConsigneeOrderAddressVo>> getConsigneeOrderAddressByCustomerId(
            @PathVariable("customerId") Long customerId) {
        return crmConsigneeAddressService.getConsigneeOrderAddressByCustomerId(customerId);
    }

}

