package com.huake.erp.business.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizGiveawayOrderBaseService;
import com.huake.erp.business.vo.req.BizGiveawayOrderAddReqVo;
import com.huake.erp.business.vo.req.BizGiveawayOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizGiveawayOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizGiveawaySourceOrderReqVo;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderDetailVo;
import com.huake.erp.business.vo.resp.BizGiveawaySourceOrderPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysUser;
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
import java.util.List;


/**
 * 赠品订单基础信息表(BizGiveawayOrderBase)表控制层
 *
 * @author jiangzc
 * @since 2023-09-18
 */
@RestController
@Api(tags = "赠品订单基础信息表管理")
@RequestMapping(ApiUrlConstant.BIZ + "/giveaway")
public class BizGiveawayOrderBaseController {

    @Resource
    private BizGiveawayOrderBaseService baseService;

    /**
     * 分页查询赠品订单列表
     *
     * @param reqVo 查询参数包装类
     * @return 赠品订单列表
     */
    @ApiOperation("分页查询赠品订单列表")
    @PostMapping("/page/todo")
    public BaseResult<Page<BizGiveawayOrderBasePageVo>> findTodoList(@RequestBody BizGiveawayOrderBaseReqVo reqVo) {
        return baseService.findList(reqVo, BizOrderStatusEnum.UN_COMPLETED.getValue());
    }

    /**
     * 分页查询赠品订单列表
     *
     * @param reqVo 查询参数包装类
     * @return 赠品订单列表
     */
    @ApiOperation("分页查询赠品订单列表")
    @PostMapping("/page/done")
    public BaseResult<Page<BizGiveawayOrderBasePageVo>> findDoneList(@RequestBody BizGiveawayOrderBaseReqVo reqVo) {
        return baseService.findList(reqVo, BizOrderStatusEnum.COMPLETED.getValue());
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人列表")
    @GetMapping("/creators")
    public BaseResult<List<SysUser>> todoCreators(@RequestParam("tab") Integer tab) {
        return baseService.creators(tab);
    }


    /**
     * 分页查询关联内销订单列表
     *
     * @return 内销订单列表
     */
    @ApiOperation("分页查询关联内销订单列表")
    @PostMapping("/sales/domestic")
    public BaseResult<Page<BizGiveawaySourceOrderPageVo>> domestic(@RequestBody BizGiveawaySourceOrderReqVo reqVo) {
        return baseService.sales(reqVo, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
    }


    /**
     * 分页查询关联出口订单列表
     *
     * @return 出口订单列表
     */
    @ApiOperation("分页查询关联出口订单列表")
    @PostMapping("/sales/export")
    public BaseResult<Page<BizGiveawaySourceOrderPageVo>> export(@RequestBody BizGiveawaySourceOrderReqVo reqVo) {
        return baseService.sales(reqVo, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
    }


    /**
     * 根据赠品订单id获取相关产品信息
     *
     * @param orderId 赠品订单id
     * @param pageVO  分页
     * @return 产品信息列表
     */
    @ApiOperation("根据赠品订单id获取相关产品信息")
    @PostMapping("/products/{id}")
    public BaseResult<Page<BizGiveawayOrderProduct>> findProducts(@PathVariable("id") Long orderId,
                                                                  @RequestBody PageVO pageVO) {
        return baseService.findProducts(orderId, pageVO);
    }

    /**
     * 获取赠品订单详情
     *
     * @param orderId 赠品订单id
     * @return 获取赠品订单对象
     */
    @ApiOperation("获取赠品订单详情")
    @GetMapping("detail/{id}")
    public BaseResult<BizGiveawayOrderDetailVo> detail(@PathVariable("id") Long orderId) {
        return baseService.detail(orderId);
    }

    /**
     * 新增数据
     *
     * @param addReqVo 实例对象
     * @return 订单主键id
     */
    @ApiOperation("新增赠品订单")
    @PostMapping("/insert")
    @SysLog(value = "新增赠品订单", logType = LogEnumType.INSERT)
    public BaseResult<Long> add(@Validated @RequestBody BizGiveawayOrderAddReqVo addReqVo) {
        return baseService.add(addReqVo, null);
    }

    /**
     * 修改赠品订单
     *
     * @param orderAddReqVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改赠品订单")
    @PostMapping("/edit")
    @SysLog(value = "修改赠品订单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody
                                      BizGiveawayOrderAddReqVo orderAddReqVo) {
        return baseService.update(orderAddReqVo, null);
    }

    /**
     * 提交赠品订单(只能单个提交审核)
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交赠品订单")
    @PostMapping("/submit")
    @SysLog(value = "提交赠品订单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> submit(@Validated @RequestBody BizGiveawayOrderApprovalReqVo approvalReqVo) {
        return baseService.submit(approvalReqVo);
    }

    /**
     * 发起审核
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("发起审核")
    @PostMapping("/approve")
    @SysLog(value = "发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> approve(@Validated @RequestBody BizGiveawayOrderApprovalReqVo approvalReqVo) {
        return baseService.approve(approvalReqVo);
    }

    /**
     * 取消审核
     *
     * @param id 赠品订单主键id
     * @return 取消结果 true-成功 false-失败
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return baseService.cancel(id);
    }

    /**
     * 删除赠品订单
     *
     * @param ids 需要删除的赠品订单
     * @return 删除订单数
     */
    @ApiOperation("删除赠品订单")
    @PostMapping("/del")
    @SysLog(value = "删除赠品订单", logType = LogEnumType.DEL)
    public BaseResult<Integer> del(@RequestBody List<Long> ids) {
        return baseService.delBatch(ids);
    }


    /**
     * 批量作废赠品订单
     *
     * @param ids 订单id列表
     * @return 作废订单数
     */
    @ApiOperation("批量作废赠品订单")
    @PostMapping("/nullify")
    @SysLog(value = "批量作废赠品订单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> nullify(@RequestBody List<Long> ids) {
        return baseService.nullify(ids);
    }

    /**
     * 批量取消作废赠品订单
     *
     * @param ids 订单id列表
     * @return 已过期的订单编码集合
     */
    @ApiOperation("批量取消作废赠品订单")
    @PostMapping("/remove_nullify")
    @SysLog(value = "批量取消作废赠品订单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> removeNullify(@RequestBody List<Long> ids) {
        return baseService.removeNullify(ids);
    }

    /**
     * 唛头信息调整
     *
     * @param bizMarkEditVo 唛头信息修改
     * @return 是否更新成功
     */
    @ApiOperation("修改唛头信息")
    @PostMapping("/edit/mark")
    @SysLog(value = "根据id获取唛头信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> editMark(@RequestBody @Validated BizMarkEditVo bizMarkEditVo) {
        return baseService.editMark(bizMarkEditVo);
    }


    /**
     * 运输信息更新
     *
     * @param transPlanEditVo 运输方案
     * @return 是否更新成功
     */
    @ApiOperation("修改运输方案信息")
    @PostMapping("/edit/trans/plan")
    @SysLog(value = "修改运输方案信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> editTransPlan(@RequestBody @Validated BizOrderTransPlanEditVo transPlanEditVo) {
        return baseService.editTransPlan(transPlanEditVo);
    }

}

