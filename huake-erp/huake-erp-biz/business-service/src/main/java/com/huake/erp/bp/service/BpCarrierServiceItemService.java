package com.huake.erp.bp.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpCarrierServiceItemMapper;
import com.huake.erp.bp.entity.BpCarrierServiceItem;
import com.huake.erp.bp.vo.req.BpCarrierServiceItemReqVo;
import com.huake.erp.bp.vo.req.BpCarrierServiceItemVo;
import com.huake.erp.bp.vo.resp.BpCarrierServiceItemPageVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Service
public class BpCarrierServiceItemService extends ServiceImpl<BpCarrierServiceItemMapper, BpCarrierServiceItem> {

    @Resource
    private BpCarrierServiceItemMapper serviceItemMapper;


    /**
     * 新增承运商服务项目
     *
     * @param serviceItemList 服务项目信息对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> insertBatch(Long id, List<BpCarrierServiceItemVo> serviceItemList) {
        // 校验参数
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BpCarrierServiceItem> serviceItems = new LinkedList<>();
        for (BpCarrierServiceItemVo e : serviceItemList) {
            BpCarrierServiceItem carrierServiceItem = new BpCarrierServiceItem();
            BeanUtil.copyProperties(e, carrierServiceItem);
            carrierServiceItem.setCarrierId(id);
            carrierServiceItem.setCreateTime(new Date());
            carrierServiceItem.setCreateName(user.getRealName());
            serviceItems.add(carrierServiceItem);
        }
        saveBatch(serviceItems);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除承运商服务项目
     *
     * @param ids 服务项目id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> remove(List<Long> ids) {
        // 校验参数
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        serviceItemMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改承运商服务项目
     *
     * @param id              承运商id
     * @param serviceItemList 服务项目信息对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void editBatch(Long id, List<BpCarrierServiceItemVo> serviceItemList) {
        baseMapper.delete(new LambdaQueryWrapper<BpCarrierServiceItem>()
                .eq(BpCarrierServiceItem::getCarrierId, id));
        insertBatch(id, serviceItemList);
    }

    /**
     * 根据承运商id查询服务项目列表
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @return 服务项目列表
     */
    public BaseResult<Page<BpCarrierServiceItemPageVo>> findList(BpCarrierServiceItemReqVo carrierServiceItemReqVo) {
        Page<BpCarrierServiceItemPageVo> page = new Page<>(carrierServiceItemReqVo.getPageNum(),
                carrierServiceItemReqVo.getPageSize());
        Page<BpCarrierServiceItemPageVo> iPage = serviceItemMapper.findList(page, carrierServiceItemReqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询全部承运商服务项目
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @return 服务项目列表
     */
    public BaseResult<List<BpCarrierServiceItemPageVo>> findAll(BpCarrierServiceItemReqVo carrierServiceItemReqVo) {
        List<BpCarrierServiceItemPageVo> serviceItemList = serviceItemMapper.findList(carrierServiceItemReqVo);
        return BaseResult.ofSuccess(serviceItemList);
    }

    /**
     * 根据id获取服务项目信息
     *
     * @param id 服务项目id
     * @return 服务项目信息
     */
    public BaseResult<BpCarrierServiceItemPageVo> getById(String id) {
        BpCarrierServiceItemPageVo serviceItem = serviceItemMapper.getById(id);
        return BaseResult.ofSuccess(serviceItem);
    }
}
